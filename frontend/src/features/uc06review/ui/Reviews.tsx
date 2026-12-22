import { useState } from "react";
import {
  members,
  teamName,
  day,
  fmt,
  check,
  type Round,
} from "../../../shared/domain.ts";
import {
  criteria,
  aggregate,
  ended,
  confirmRound,
  ballot,
} from "../../../shared/work.ts";
import {
  Title,
  Panel,
  Table,
  Notice,
  Person,
  Form,
  Field,
  Empty,
  Submit,
  Modal,
  Bar,
  Badge,
  useApp,
} from "../../../shared/ui";
export function Reviews() {
  const { s, user, g, run } = useApp(),
    gv = user === "gv";
  const [group, pick] = useState(gv ? Object.keys(s.projects)[0] : g),
    [creating, show] = useState(false),
    [index, choose] = useState(-1),
    [target, rate] = useState("");
  const p = s.projects[group],
    ids = members(s, group),
    close = () => show(false);
  if (!p) return <Empty>Chưa có dự án để đánh giá.</Empty>;
  const rounds = p.rounds,
    i = index === -1 ? rounds.length - 1 : index,
    r = rounds[i],
    total = ids.length * (ids.length - 1);
  const active = r && !ended(r) && day() >= r.start && !p.summary;
  const form = r?.forms.find((b) => b.from === user && b.to === target);
  if (!gv && r && target)
    return (
      <Form
        submit={async (v) => {
          if (
            await run((x) =>
              ballot(x.projects[group].rounds[i], members(x, group), user, {
                from: user,
                to: target,
                scores: r.criteria.map((_, n) => +v["score" + n]),
                comment: v.comment,
              }),
            )
          )
            rate("");
        }}
      >
        <Title
          title="Phiếu đánh giá"
          sub={teamName(group) + " · " + r.title + " · Thang điểm 1 – " + r.max}
        >
          <button type="button" onClick={() => rate("")}>
            Quay lại
          </button>
          {active && (
            <button className="primary">
              {form ? "Lưu thay đổi" : "Gửi phiếu"}
            </button>
          )}
        </Title>
        <div className="split">
          <Panel title="Tiêu chí">
            <Person id={target} />
            {r.criteria.map((c, n) => (
              <div className="between criterion" key={c.name}>
                <strong>
                  {c.name} <Badge>{c.weight}%</Badge>
                </strong>
                <div className="actions">
                  {Array.from({ length: r.max }, (_, j) => (
                    <label key={j} className="score">
                      <input
                        type="radio"
                        disabled={!active}
                        required
                        name={"score" + n}
                        value={j + 1}
                        defaultChecked={form?.scores[n] === j + 1}
                      />
                      <span>{j + 1}</span>
                    </label>
                  ))}
                </div>
              </div>
            ))}
          </Panel>
          <Panel title="Nhận xét">
            {active ? (
              <Field
                name="comment"
                label="Nhận xét (tùy chọn)"
                type="area"
                required={false}
                value={form?.comment}
              />
            ) : (
              form?.comment
            )}
            <small>Chỉ giảng viên phụ trách được xem kết quả chi tiết.</small>
          </Panel>
        </div>
      </Form>
    );
  return (
    <>
      <Title
        title="Đánh giá chéo"
        sub={
          gv
            ? "Thiết lập thời gian, tiêu chí và thang điểm."
            : r
              ? "Hạn nộp " + fmt(r.end)
              : "Chưa có đợt đánh giá"
        }
      >
        {gv ? (
          <>
            <select
              aria-label="Chọn nhóm"
              value={group}
              onChange={(e) => {
                pick(e.target.value);
                choose(-1);
              }}
            >
              {Object.keys(s.projects).map((k) => (
                <option key={k} value={k}>
                  {teamName(k)}
                </option>
              ))}
            </select>
            <button
              className="primary"
              disabled={!!p.summary || rounds.some((q) => q.confirmed)}
              onClick={() => show(true)}
            >
              + Mở đợt mới
            </button>
          </>
        ) : (
          r && (
            <select
              aria-label="Chọn đợt"
              value={i}
              onChange={(e) => choose(+e.target.value)}
            >
              {rounds.map((q, j) => (
                <option key={j} value={j}>
                  {q.title}
                </option>
              ))}
            </select>
          )
        )}
      </Title>
      {gv ? (
        <>
          <Panel title="Các đợt đánh giá">
            <Table
              headers={[
                "Đợt",
                "Thời gian",
                "Tiêu chí",
                "Đã nộp",
                "Trạng thái",
                "",
              ]}
              rows={rounds.map((q, j) => [
                q.title,
                fmt(q.start) + " – " + fmt(q.end),
                q.criteria.length,
                <Bar
                  value={
                    total ? Math.round((q.forms.length * 100) / total) : null
                  }
                />,
                <Badge tone="violet">
                  {q.confirmed
                    ? "Đã xác nhận"
                    : ended(q)
                      ? "Đã kết thúc"
                      : q.start > day()
                        ? "Sắp mở"
                        : "Đang mở"}
                </Badge>,
                ended(q) ? (
                  <button onClick={() => choose(j)}>Kết quả</button>
                ) : (
                  <button
                    disabled={q.start > day() || !!p.summary}
                    onClick={async () => {
                      if (
                        confirm("Đóng đợt và ngừng nhận phiếu?") &&
                        (await run((x) => {
                          x.projects[group].rounds[j].closed = true;
                        }))
                      )
                        choose(j);
                    }}
                  >
                    Đóng đợt
                  </button>
                ),
              ])}
            />
          </Panel>
          {r && ended(r) && (
            <Panel
              title={"Kết quả · " + r.title}
              extra={
                !r.confirmed && (
                  <button
                    className="primary"
                    disabled={rounds.some((q) => q.confirmed) || !!p.summary}
                    onClick={() =>
                      run((x) => {
                        const rs = x.projects[group].rounds;
                        confirmRound(rs, rs[i]);
                      })
                    }
                  >
                    Xác nhận kết quả
                  </button>
                )
              }
            >
              <Table
                headers={[
                  "Sinh viên",
                  "Đã nhận",
                  "Thiếu",
                  ...r.criteria.map((c) => c.name),
                ]}
                rows={aggregate(r, ids).map((row) => [
                  <Person id={row.student} />,
                  row.received,
                  row.missing,
                  ...row.values.map((v) => v?.toFixed(2) ?? "—"),
                ])}
              />
              <details>
                <summary>Chi tiết phiếu</summary>
                <Table
                  headers={[
                    "Người gửi",
                    "Người nhận",
                    "Điểm theo tiêu chí",
                    "Nhận xét",
                  ]}
                  rows={r.forms.map((b) => [
                    <Person id={b.from} />,
                    <Person id={b.to} />,
                    b.scores.join(" · "),
                    b.comment,
                  ])}
                />
              </details>
            </Panel>
          )}
          <Panel title="Bộ tiêu chí mặc định">
            <div className="between">
              {criteria.map((c) => (
                <div key={c.name}>
                  {c.name}
                  <small>Trọng số {c.weight}%</small>
                </div>
              ))}
            </div>
          </Panel>
        </>
      ) : r ? (
        <>
          <Notice>
            Bạn đã nộp {r.forms.filter((b) => b.from === user).length}/
            {ids.length - 1} phiếu.{" "}
            {active
              ? "Được sửa phiếu trong hạn."
              : "Đợt hiện không nhận phiếu."}
          </Notice>
          <div className="split">
            <Panel title={"Thành viên " + teamName(group)}>
              {ids
                .filter((id) => id !== user)
                .map((id) => {
                  const sent = r.forms.some(
                    (b) => b.from === user && b.to === id,
                  );
                  return (
                    <div className="between criterion" key={id}>
                      <Person id={id} sub={s.entries[id].role} />
                      <div className="actions">
                        <Badge tone={sent ? "green" : "gray"}>
                          {sent ? "Đã đánh giá" : "Chưa đánh giá"}
                        </Badge>
                        <button
                          disabled={!sent && !active}
                          className={sent ? "" : "primary"}
                          onClick={() => rate(id)}
                        >
                          {sent ? "Xem lại" : "Đánh giá"}
                        </button>
                      </div>
                    </div>
                  );
                })}
            </Panel>
            <Panel title="Tiêu chí của đợt">
              {r.criteria.map((c) => (
                <div key={c.name} className="between">
                  {c.name}
                  <Badge>{c.weight}%</Badge>
                </div>
              ))}
            </Panel>
          </div>
        </>
      ) : (
        <Empty>Chưa có đợt đánh giá.</Empty>
      )}
      {creating && (
        <Modal title={"Mở đợt mới · " + teamName(group)} close={close}>
          <Form
            submit={async (v) => {
              if (
                await run((x) => {
                  const list = v.list.split("\n").map((l) => {
                    const [name, w] = l.split("|");
                    return { name: name.trim(), weight: Number(w) };
                  });
                  check(
                    list.every((c) => c.name && c.weight > 0) &&
                      new Set(list.map((c) => c.name)).size === list.length &&
                      list.reduce((n, c) => n + c.weight, 0) === 100,
                    "Tiêu chí cần khác nhau, tổng trọng số bằng 100.",
                  );
                  check(
                    v.title && v.start <= v.end && v.end >= day(),
                    "Kiểm tra tên và thời gian đợt.",
                  );
                  const q: Round = {
                    title: v.title,
                    criteria: list,
                    start: v.start,
                    end: v.end,
                    max: +v.max,
                    forms: [],
                    closed: false,
                    confirmed: false,
                  };
                  x.projects[group].rounds.push(q);
                })
              ) {
                choose(-1);
                close();
              }
            }}
          >
            <Field name="title" label="Tên đợt" />
            <div className="grid">
              <Field type="date" label="Mở từ" name="start" value={day()} />
              <Field type="date" label="Đến hết" name="end" value={day(7)} />
            </div>
            <Field
              type="number"
              name="max"
              label="Điểm tối đa"
              value={5}
              minimum={2}
              limit={10}
            />
            <Field
              type="area"
              name="list"
              label="Mỗi dòng ghi tên tiêu chí | trọng số (%)"
              value={criteria.map((c) => c.name + " | " + c.weight).join("\n")}
            />
            <Submit close={close}>Mở đợt</Submit>
          </Form>
        </Modal>
      )}
    </>
  );
}
