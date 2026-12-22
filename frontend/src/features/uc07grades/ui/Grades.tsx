import { useState } from "react";
import {
  check,
  fmt,
  day,
  people,
  teamName,
  members,
  mean,
  type Summary,
} from "../../../shared/domain.ts";
import { rate } from "../../../shared/work.ts";
import { adjust, appeal, conclude, resolveAppeal } from "../../../shared/scoring.ts";
import {
  Title,
  Notice,
  Table,
  Panel,
  Form,
  Field,
  Modal,
  Submit,
  Stats,
  Person,
  Empty,
  excel,
  useApp,
} from "../../../shared/ui";
const headers = [
  "Sinh viên",
  "Tiến độ",
  "Làm việc nhóm",
  "Đánh giá chéo",
  "Lượt thiếu",
  "Điểm",
];
function rows(b: Summary) {
  return b.scores.map((r) => [
    people[r.student],
    +r.progress.toFixed(2),
    r.teamwork,
    +r.peer.toFixed(2),
    r.missing,
    r.grade,
  ]);
}
export function Grades({ appeals = false }: { appeals?: boolean }) {
  const { s, user, g, run } = useApp(),
    gv = user === "gv",
    ql = user === "ql";
  const [id, pick] = useState(gv ? Object.keys(s.projects)[0] : g),
    [modal, show] = useState("");
  const p = s.projects[id],
    b = p?.summary,
    ids = members(s, id),
    close = () => show("");
  if (ql) {
    const projects = Object.entries(s.projects).filter(
      ([, x]) => x.summary?.published,
    );
    const scores = projects.flatMap(([, x]) => x.summary!.scores);
    const table = projects.map(([k, x]) => [
      teamName(k),
      s.topics[x.topic].title,
      rate(x.tasks) ?? "—",
      mean(x.summary!.scores.map((y) => y.grade))!.toFixed(2),
      x.summary!.appeals.length,
    ]);
    const cols = ["Nhóm", "Dự án", "Tiến độ (%)", "Điểm TB", "Phúc khảo"];
    return (
      <>
        <Title
          title="Báo cáo học phần"
          sub="IT4082 · 2026.1 · Chỉ đọc các kết quả đã công bố"
        >
          <button
            disabled={!table.length}
            onClick={() => excel("Hoc-phan", cols, table)}
          >
            Xuất Excel
          </button>
        </Title>
        <Stats
          items={[
            [
              "Điểm trung bình",
              mean(scores.map((r) => r.grade))?.toFixed(2) ?? "—",
            ],
            ["Sinh viên", scores.length],
            [
              "Phúc khảo",
              projects.flatMap(([, x]) => x.summary!.appeals).length,
            ],
            [
              "Nhóm đã công bố",
              projects.length + "/" + Object.keys(s.projects).length,
            ],
          ]}
        />
        <Panel title="Theo nhóm">
          <Table headers={cols} rows={table} />
        </Panel>
      </>
    );
  }
  if (appeals) {
    const all = Object.entries(s.projects).flatMap(
      ([k, x]) => x.summary?.appeals.map((a, i) => ({ ...a, k, i })) ?? [],
    );
    const chosen = all.find((a) => a.k + "/" + a.i === modal);
    return (
      <>
        <Title
          title="Yêu cầu phúc khảo"
          sub="Ghi kết luận cả khi giữ nguyên điểm."
        />
        <Panel>
          <Table
            headers={["Sinh viên", "Nhóm", "Nội dung", "Kết luận"]}
            rows={all.map((a) => [
              <Person id={a.student} />,
              teamName(a.k),
              <>
                {a.message}
                <small>{a.time}</small>
              </>,
              a.conclusion || (
                <button onClick={() => show(a.k + "/" + a.i)}>Xử lý</button>
              ),
            ])}
          />
        </Panel>
        {chosen && (
          <Modal title={"Phúc khảo · " + people[chosen.student]} close={close}>
            <Form
              submit={async (v) => {
                if (
                  await run((x) =>
                    resolveAppeal(
                      x.projects[chosen.k].summary!,
                      chosen.i,
                      v.reason,
                      v.value === "" ? undefined : +v.value,
                    ),
                  )
                )
                  close();
              }}
            >
              {chosen.message}
              <strong>
                Điểm hiện tại{" "}
                {
                  s.projects[chosen.k].summary!.scores.find(
                    (r) => r.student === chosen.student,
                  )?.grade
                }
              </strong>
              <Field label="Kết luận" name="reason" type="area" />
              <Field
                label="Điểm mới (để trống nếu giữ nguyên)"
                type="number"
                name="value"
                minimum={0}
                limit={10}
                step={0.1}
                required={false}
              />
              <Submit close={close}>Gửi kết luận</Submit>
            </Form>
          </Modal>
        )}
      </>
    );
  }
  if (!p) return <Empty>Chưa có dự án.</Empty>;
  const own = b?.scores.find((r) => r.student === user);
  if (!gv)
    return (
      <>
        <Title
          title="Kết quả học phần"
          sub={"IT4082 · " + teamName(id) + " · " + p.id}
        />
        {b?.published && own ? (
          <>
            <Notice>Kết quả tạm thời · Hạn phúc khảo {fmt(b.published)}</Notice>
            <Stats
              items={[
                ["Tiến độ", own.progress.toFixed(2)],
                ["Làm việc nhóm", own.teamwork],
                ["Đánh giá chéo", own.peer.toFixed(2)],
                ["Điểm tổng kết", own.grade],
              ]}
            />
            <Panel title="Cách tính điểm">
              <div>
                Tiến độ cá nhân × 40% + làm việc nhóm × 30% + đánh giá chéo ×
                30%
              </div>
              <small>
                {own.missing
                  ? "Thiếu " +
                    own.missing +
                    " lượt đánh giá. Điểm chỉ tính trên các phiếu đã nhận."
                  : "Đã nhận đủ lượt đánh giá chéo."}
              </small>
              {b.changes
                .filter((c) => c.student === user)
                .map((c, i) => (
                  <div key={i}>
                    Điều chỉnh từ {c.before} thành {c.after} · {c.reason}
                  </div>
                ))}
            </Panel>
            <Panel title="Phúc khảo">
              {b.appeals
                .filter((a) => a.student === user)
                .map((a, i) => (
                  <div key={i}>
                    {a.message}
                    <small>
                      {a.time} · {a.conclusion || "Chờ xử lý"}
                    </small>
                  </div>
                ))}
              {b.published >= day() ? (
                <Form
                  key={b.appeals.length}
                  submit={(v) =>
                    run(
                      (x) => appeal(x.projects[id].summary!, user, v.message),
                      "Đã gửi phúc khảo",
                    )
                  }
                >
                  <Field
                    type="area"
                    name="message"
                    label="Nội dung phúc khảo"
                  />
                  <button className="primary">Gửi phúc khảo</button>
                </Form>
              ) : (
                <small>Đã hết hạn phúc khảo</small>
              )}
            </Panel>
          </>
        ) : (
          <Panel>
            <Empty>Kết quả chưa được công bố</Empty>
          </Panel>
        )}
      </>
    );
  const r = p.rounds.find((x) => x.confirmed);
  return (
    <>
      <Title
        title="Báo cáo tổng kết"
        sub={p.id + " · " + s.topics[p.topic].title}
      >
        <select
          value={id}
          aria-label="Chọn nhóm"
          onChange={(e) => pick(e.target.value)}
        >
          {Object.keys(s.projects).map((k) => (
            <option value={k} key={k}>
              {teamName(k)}
            </option>
          ))}
        </select>
        {b && (
          <>
            <button onClick={() => window.print()}>In / PDF</button>
            <button onClick={() => excel(p.id, headers, rows(b))}>
              Xuất Excel
            </button>
            {!b.published && (
              <button className="primary" onClick={() => show("publish")}>
                Công bố tạm thời
              </button>
            )}
          </>
        )}
      </Title>
      <Notice tone="yellow">
        Công thức demo · 40% tiến độ cá nhân đã duyệt, 30% làm việc nhóm và 30%
        đánh giá chéo theo trọng số. Lượt thiếu được ghi riêng.
      </Notice>
      {b ? (
        <>
          <Panel
            title={
              b.published
                ? "Đã công bố · Hạn phúc khảo " + fmt(b.published)
                : "Bản nháp"
            }
            extra={<small>Chốt nguồn lúc {b.at}</small>}
          >
            <Table
              headers={[...headers, ""]}
              rows={rows(b).map((row, i) => [
                ...row,
                <button
                  className="link"
                  onClick={() => show(b.scores[i].student)}
                >
                  Điều chỉnh
                </button>,
              ])}
            />
            <details>
              <summary>Nguồn tính điểm · {b.snapshot.round.title}</summary>
              {b.scores.map((row) => (
                <div key={row.student}>
                  {people[row.student]} · {row.sourceId} · Nhiệm vụ{" "}
                  {b.snapshot.tasks
                    .filter((t) => t.owner === row.student)
                    .map((t) => t.id + (t.approved ? " ✓" : ""))
                    .join(", ")}
                </div>
              ))}
            </details>
          </Panel>
          <Panel title="Lịch sử điều chỉnh">
            <Table
              headers={[
                "Sinh viên",
                "Điểm cũ",
                "Điểm mới",
                "Lý do",
                "Thời gian",
              ]}
              rows={b.changes.map((a) => [
                people[a.student],
                a.before,
                a.after,
                a.reason,
                a.time,
              ])}
            />
          </Panel>
          {modal && (
            <Modal
              title={
                modal === "publish"
                  ? "Công bố tạm thời"
                  : "Điều chỉnh · " + people[modal]
              }
              close={close}
            >
              <Form
                submit={async (v) => {
                  if (
                    await run((x) => {
                      const report = x.projects[id].summary!;
                      if (modal === "publish") {
                        check(
                          !report.published && v.end >= day(),
                          "Hạn phúc khảo không hợp lệ.",
                        );
                        report.published = v.end;
                      } else adjust(report, modal, +v.value, v.reason);
                    })
                  )
                    close();
                }}
              >
                {modal === "publish" ? (
                  <Field
                    type="date"
                    minimum={day()}
                    name="end"
                    label="Hạn phúc khảo"
                  />
                ) : (
                  <>
                    <Field
                      label="Điểm mới"
                      type="number"
                      name="value"
                      minimum={0}
                      limit={10}
                      step={0.1}
                    />
                    <Field label="Lý do" type="area" name="reason" />
                  </>
                )}
                <Submit close={close}>Xác nhận</Submit>
              </Form>
            </Modal>
          )}
        </>
      ) : (
        <Panel title="Kết thúc dự án và chốt nguồn">
          {!r && (
            <Notice tone="red">Chưa có đợt đánh giá chéo đã xác nhận.</Notice>
          )}
          <Form
            key={id}
            submit={(v) => {
              if (confirm("Kết thúc dự án và khóa nguồn tính điểm?"))
                run((x) =>
                  conclude(
                    x,
                    id,
                    Object.fromEntries(ids.map((i) => [i, +v[i]])),
                  ),
                );
            }}
          >
            <Table
              headers={[
                "Sinh viên",
                "Tiến độ cá nhân",
                "Lượt đánh giá",
                "Làm việc nhóm",
              ]}
              rows={ids.map((i) => {
                const progress = rate(p.tasks.filter((t) => t.owner === i)),
                  count = r?.forms.filter((f) => f.to === i).length;
                return [
                  <Person id={i} />,
                  progress === null ? "Thiếu nhiệm vụ" : progress + "%",
                  count ?? "Chưa xác nhận",
                  <input
                    type="number"
                    name={i}
                    aria-label={"Điểm " + people[i]}
                    required
                    step=".1"
                    min="0"
                    max="10"
                  />,
                ];
              })}
            />
            <button disabled={!r} className="primary">
              Kết thúc dự án và tổng hợp điểm
            </button>
          </Form>
        </Panel>
      )}
    </>
  );
}
