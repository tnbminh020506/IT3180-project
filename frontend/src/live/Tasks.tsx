import { useState } from "react";
import {
  Badge,
  Bar,
  Empty,
  Field,
  Form,
  Notice,
  Panel,
  Table,
  Title,
  type Values,
} from "../ui";
import {
  dateTime,
  iso,
  local,
  useLive,
  useQuery,
  type Task,
} from "./workspace";

const columns = ["Cần làm", "Đang thực hiện", "Chờ duyệt", "Hoàn thành"];
const tones = ["gray", "blue", "yellow", "green"];
const stage = (t: Task) =>
  t.approval_status === "APPROVED"
    ? 3
    : t.approval_status === "PENDING"
      ? 2
      : t.reported_status === "IN_PROGRESS"
        ? 1
        : 0;
const percent = (t: Task) => (stage(t) >= 2 ? 100 : (t.percentage ?? 0));

function Editor({ task, close }: { task?: Task; close: () => void }) {
  const w = useLive();
  return (
    <Form
      submit={async (v) => {
        const saved = await w.run(
          task
            ? "/tasks/" + task.id + "?version=" + task.version
            : w.projectPath + "/tasks",
          { ...v, week: +v.week, deadline: iso(v.deadline) },
          task ? "PUT" : "POST",
        );
        if (saved) close();
      }}
    >
      <Field name="title" label="Tên nhiệm vụ" value={task?.title} />
      <div className="grid">
        <Field
          name="week"
          label="Tuần"
          type="number"
          minimum={1}
          value={task?.week ?? 1}
        />
        <Field name="position" label="Vị trí" value={task?.position} />
      </div>
      <Field
        name="deadline"
        label="Hạn hoàn thành"
        type="datetime-local"
        value={task ? local(task.deadline) : local(undefined, 7)}
      />
      <footer>
        <button type="button" onClick={close}>
          Hủy
        </button>
        <button className="primary">Lưu nhiệm vụ</button>
      </footer>
    </Form>
  );
}

export function Tasks() {
  const w = useLive();
  const [selected, set] = useState("");
  const [filter, show] = useState("all");
  const task = w.board.tasks.find((t) => t.id === selected);
  const list = w.board.tasks.filter(
    (t) =>
      filter === "all" ||
      (filter === "mine"
        ? t.member_id === w.mine?.member_id
        : filter === "available"
          ? !t.member_id
          : stage(t) === 2),
  );
  if (task) return <Details key={task.id} t={task} back={() => set("")} />;
  return (
    <>
      <Title
        title="Bảng nhiệm vụ"
        sub={w.project.name + " · " + w.topicName(w.project)}
      >
        {w.active && w.leader && (
          <button className="primary" onClick={() => set("new")}>
            + Thêm nhiệm vụ
          </button>
        )}
      </Title>
      {selected === "new" && (
        <Panel title="Nhiệm vụ mới">
          <Editor close={() => set("")} />
        </Panel>
      )}
      <div className="actions">
        {Object.entries({
          all: "Tất cả",
          ...(w.student ? { mine: "Của tôi" } : {}),
          available: "Chưa phân công",
          pending: "Chờ duyệt",
        }).map(([id, label]) => (
          <button
            key={id}
            className={filter === id ? "selected" : ""}
            onClick={() => show(id)}
          >
            {label}
          </button>
        ))}
      </div>
      <div className="board">
        {columns.map((title, i) => (
          <div className="column" key={title}>
            <div className="between">
              <strong>{title}</strong>
              <Badge tone={tones[i]}>
                {list.filter((t) => stage(t) === i).length}
              </Badge>
            </div>
            {list
              .filter((t) => stage(t) === i)
              .map((t) => (
                <button
                  className="card task"
                  key={t.id}
                  onClick={() => set(t.id)}
                >
                  <div className="between">
                    <Badge tone={tones[i]}>{t.position}</Badge>
                    <small>Tuần {t.week}</small>
                  </div>
                  <strong>{t.title}</strong>
                  <Bar value={percent(t)} />
                  <small>{w.name(t.member_id)}</small>
                  <small>{dateTime(t.deadline)}</small>
                </button>
              ))}
          </div>
        ))}
      </div>
    </>
  );
}
type Report = {
  id: string;
  content: string;
  submitterId: string;
  status: string;
};
function Submission({ t, report }: { t: Task; report?: Report }) {
  const w = useLive();
  return (
    <details>
      <summary>{report ? "Chỉnh sửa báo cáo" : "Nộp báo cáo"}</summary>
      <Form
        submit={(v) =>
          w.run(
            report ? "/reports/" + report.id : "/tasks/" + t.id + "/reports",
            v,
            report ? "PUT" : "POST",
          )
        }
      >
        <Field
          name="content"
          type="area"
          label="Nội dung"
          value={report?.content}
        />
        <Field name="hash" label="Mã commit Git (7–64 ký tự hệ 16)" />
        <small>Thông điệp commit phải chứa mã nhiệm vụ {t.id}</small>
        <Field name="message" label="Thông điệp commit" />
        <button className="primary">Gửi báo cáo</button>
      </Form>
    </details>
  );
}
function ReportCard({ r, t }: { r: Report; t: Task }) {
  const w = useLive();
  const link = "/reports/" + r.id;
  const comments = useQuery<{ content: string; at: string }[]>(
    link + "/comments",
  );
  return (
    <Panel
      title={w.name(r.submitterId)}
      extra={
        <Badge>
          {r.status === "APPROVED"
            ? "Đã duyệt"
            : r.status === "REVISION"
              ? "Cần sửa"
              : "Đã nộp"}
        </Badge>
      }
    >
      {r.content}
      {w.active &&
        r.status !== "APPROVED" &&
        w.mine?.member_id === r.submitterId && <Submission t={t} report={r} />}
      {comments?.error && <Notice tone="red">{comments.error}</Notice>}
      {comments?.data?.map((c) => (
        <div key={c.at}>
          {c.content}
          <small>{dateTime(c.at)}</small>
        </div>
      ))}
      {w.active && (w.teacher || w.leader) && (
        <Form submit={(v) => w.run(link + "/comments", v.text)}>
          <Field name="text" label="Nhận xét" />
          <button>Gửi nhận xét</button>
        </Form>
      )}
      {w.active && w.leader && r.status !== "APPROVED" && (
        <div className="actions">
          <button onClick={() => w.run(link + "/decision?approved=false")}>
            Yêu cầu sửa
          </button>
          <button
            className="primary"
            onClick={() => w.run(link + "/decision?approved=true")}
          >
            Duyệt báo cáo
          </button>
        </div>
      )}
    </Panel>
  );
}
function Details({ t, back }: { t: Task; back: () => void }) {
  const w = useLive();
  const [editing, edit] = useState(false);
  const link = "/tasks/" + t.id;
  const version = "?version=" + t.version;
  const reports = useQuery<Report[]>(link + "/reports");
  const history = useQuery<{
    updates: { at: string; note: string; result: string; percentage: number }[];
  }>(link);
  const mine = w.student && !!t.member_id && t.member_id === w.mine?.member_id;
  const can = w.active && stage(t) !== 3;
  function update(v: Values) {
    return w.run(link + "/updates" + version, {
      ...v,
      percentage:
        v.status === "DONE"
          ? 100
          : v.status === "NOT_STARTED"
            ? 0
            : +v.percentage,
    });
  }
  return (
    <>
      <Title
        title={t.title}
        sub={w.name(t.member_id) + " · " + dateTime(t.deadline)}
      >
        <button onClick={back}>← Bảng nhiệm vụ</button>
      </Title>
      <div className="split">
        <div className="stack">
          <Panel
            title={"Tuần " + t.week + " · " + t.position}
            extra={<Badge tone={tones[stage(t)]}>{columns[stage(t)]}</Badge>}
          >
            <Bar value={percent(t)} />
            {can && w.leader && (
              <div className="actions">
                <button onClick={() => edit(!editing)}>Sửa nhiệm vụ</button>
                {!reports?.data?.length && !history?.data?.updates.length && (
                  <button
                    className="danger"
                    onClick={async () => {
                      if (
                        confirm("Xóa nhiệm vụ này?") &&
                        (await w.run(link + version, undefined, "DELETE"))
                      )
                        back();
                    }}
                  >
                    Xóa
                  </button>
                )}
              </div>
            )}
            {editing && can && <Editor task={t} close={() => edit(false)} />}
            {can && w.student && !t.member_id && (
              <button
                className="primary"
                onClick={() => w.run(link + "/claim" + version)}
              >
                Nhận nhiệm vụ
              </button>
            )}
            {can && w.leader && !t.member_id && (
              <Form
                submit={(v) =>
                  w.run(link + "/assign" + version + "&member=" + v.member)
                }
              >
                <Field
                  label="Giao cho"
                  name="member"
                  options={Object.fromEntries(
                    w.members.map((m) => [m.member_id, m.full_name]),
                  )}
                />
                <button>Phân công</button>
              </Form>
            )}
            {can && mine && !t.accepted_at && (
              <button onClick={() => w.run(link + "/accept" + version)}>
                Xác nhận nhận việc
              </button>
            )}
            {can && mine && t.accepted_at && (
              <Form key={t.version} submit={update}>
                <div className="grid">
                  <Field
                    label="Trạng thái"
                    name="status"
                    value={
                      t.reported_status === "DONE" ? "DONE" : "IN_PROGRESS"
                    }
                    options={{
                      IN_PROGRESS: "Đang làm",
                      DONE: "Đã thực hiện",
                      NOT_STARTED: "Chưa làm",
                    }}
                  />
                  <Field
                    label="Tiến độ khi đang làm (%)"
                    name="percentage"
                    type="number"
                    minimum={0}
                    limit={100}
                    value={percent(t)}
                  />
                </div>
                <Field label="Nội dung cập nhật" name="note" />
                <Field label="Kết quả" name="result" required={false} />
                <button className="primary">Cập nhật tiến độ</button>
              </Form>
            )}
            {can && w.leader && stage(t) === 2 && (
              <button
                className="primary"
                onClick={() =>
                  w.run(
                    link + "/approve" + version + "&updateId=" + t.update_id,
                  )
                }
              >
                Duyệt hoàn thành
              </button>
            )}
          </Panel>
          <Panel title="Lịch sử tiến độ">
            {history?.error || (
              <Table
                headers={["Thời gian", "Nội dung", "Kết quả", "%"]}
                rows={
                  history?.data?.updates.map((x) => [
                    dateTime(x.at),
                    x.note,
                    x.result,
                    x.percentage,
                  ]) ?? []
                }
              />
            )}
          </Panel>
        </div>
        <div className="stack">
          <Panel title="Báo cáo công việc">
            {w.active && mine && t.accepted_at && <Submission t={t} />}
            {reports?.error ||
              (!reports?.data?.length && <Empty>Chưa có báo cáo</Empty>)}
          </Panel>
          {reports?.data?.map((r) => (
            <ReportCard key={r.id} t={t} r={r} />
          ))}
        </div>
      </div>
    </>
  );
}

export function Progress() {
  const w = useLive();
  return (
    <>
      <Title title="Tiến độ dự án" sub={w.topicName(w.project)} />
      <Panel title="Đóng góp theo thành viên">
        <Table
          headers={["Thành viên", "Nhiệm vụ", "Đã duyệt", "Tỷ lệ hoàn thành"]}
          rows={w.members.map((m) => {
            const tasks = w.board.tasks.filter(
              (t) => t.member_id === m.member_id,
            );
            const count = tasks.filter((t) => stage(t) === 3).length;
            return [
              m.full_name,
              tasks.length,
              count,
              <Bar
                value={
                  tasks.length ? Math.round((100 * count) / tasks.length) : null
                }
              />,
            ];
          })}
        />
      </Panel>
      <Panel title="Nhận xét dự án">
        {w.active && (w.teacher || w.leader) && (
          <Form
            key={w.board.comments.length}
            submit={(v) => w.run(w.projectPath + "/comments", v.text)}
          >
            <Field name="text" type="area" label="Nhận xét mới" />
            <button className="primary">Gửi nhận xét</button>
          </Form>
        )}
        {w.board.comments.map((c) => (
          <div key={c.at}>
            <strong>{c.full_name}</strong>
            <small>{dateTime(c.at)}</small>
            <p>{c.text}</p>
          </div>
        ))}
        {!w.board.comments.length && <Empty>Chưa có nhận xét</Empty>}
      </Panel>
    </>
  );
}
