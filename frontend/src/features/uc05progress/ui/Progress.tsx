import { useState } from "react";
import { Clock, MessageSquare } from "lucide-react";
import {
  check,
  people,
  fmt,
  members,
  stamp,
  teamName,
  roles,
  mean,
  type Task,
  type TaskStatus,
  type Project,
} from "../../../shared/domain.ts";
import {
  editTask,
  stage,
  columns,
  rate,
  late,
  type TaskAction,
} from "../../../shared/work.ts";
import {
  useApp,
  Form,
  Field,
  Title,
  Panel,
  Bar,
  Badge,
  Table,
  Empty,
  Modal,
  Submit,
  Stats,
  Notice,
  Person,
  excel,
} from "../../../shared/ui";
export function Status({ task: t }: { task: Task }) {
  return (
    <Badge
      tone={late(t) ? "red" : ["gray", "blue", "violet", "green"][stage(t)]}
    >
      {late(t) ? "Quá hạn" : columns[stage(t)]}
    </Badge>
  );
}
export function TaskEditor({
  task: t,
  close,
}: {
  task?: Task;
  close: () => void;
}) {
  const { user, s, g, run } = useApp(),
    p = s.projects[g];
  return (
    <Modal title={t ? "Sửa nhiệm vụ" : "Tạo nhiệm vụ"} close={close}>
      <Form
        submit={async (v) => {
          if (
            await run((x) =>
              editTask(x, g, user, t, {
                kind: "save",
                data: {
                  title: v.title,
                  due: v.due,
                  owner: v.owner,
                  position: v.position,
                  week: +v.week,
                  details: v.details,
                },
              }),
            )
          )
            close();
        }}
      >
        <Field label="Tên nhiệm vụ" name="title" value={t?.title} />
        <div className="grid">
          <label>
            Mã nhiệm vụ
            <input disabled value={t?.id ?? "TM-" + p.next} />
          </label>
          <Field
            label="Người phụ trách"
            name="owner"
            value={t?.owner}
            required={false}
            options={{
              "": "Để trống cho thành viên tự nhận",
              ...Object.fromEntries(
                members(s, g).map((id) => [id, people[id]]),
              ),
            }}
          />
          <Field
            label="Tuần thực hiện"
            name="week"
            type="number"
            minimum={1}
            value={t?.week ?? 1}
          />
          <Field
            label="Hạn chót"
            name="due"
            type="date"
            limit={p.end}
            value={t?.due ?? p.end}
          />
        </div>
        <Field
          label="Vị trí"
          name="position"
          options={Object.fromEntries(roles.map((r) => [r, r]))}
          value={t?.position}
        />
        <Field
          label="Mô tả"
          type="area"
          name="details"
          value={t?.details}
          required={false}
        />
        <small>Hạn không vượt {fmt(p.end)}. Commit cần chứa mã nhiệm vụ.</small>
        <Submit close={close}>{t ? "Lưu thay đổi" : "Tạo nhiệm vụ"}</Submit>
      </Form>
    </Modal>
  );
}
function ProjectComments({ group }: { group: string }) {
  const { user, s, run, leader } = useApp(),
    p = s.projects[group];
  const [note, setNote] = useState("");
  return (
    <Panel title="Nhận xét dự án">
      {p.comments.map((v, i) => (
        <div key={i} className="line">
          <MessageSquare />
          {v}
        </div>
      ))}
      {!p.summary && (leader || user === "gv") ? (
        <Form
          submit={async () => {
            if (
              await run((x) => {
                check(note.trim(), "Nhập nhận xét.");
                x.projects[group].comments.push(
                  people[user] + " · " + stamp() + " · " + note.trim(),
                );
              })
            )
              setNote("");
          }}
        >
          <textarea
            aria-label="Nhận xét dự án"
            required
            placeholder="Nhận xét chung về tiến độ của nhóm…"
            value={note}
            onChange={(e) => setNote(e.target.value)}
          />
          <button>Gửi nhận xét</button>
        </Form>
      ) : (
        !p.comments.length && <small>Chưa có nhận xét</small>
      )}
    </Panel>
  );
}
export function Tasks({ id }: { id?: string }) {
  const { s, g, user, run, leader, go } = useApp(),
    p = s.projects[g];
  const [mine, setMine] = useState(false),
    [edit, show] = useState(false),
    [over, filter] = useState(false);
  if (!p)
    return (
      <Empty>
        Cần chốt cả nhóm và đề tài để tạo dự án.
        <button onClick={() => go("topics")}>Đề tài & dự án</button>
      </Empty>
    );
  const tasks = p.tasks.filter(
      (t) => (!mine || t.owner === user) && (!over || late(t)),
    ),
    task = p.tasks.find((t) => t.id === id);
  if (task) return <Detail task={task} group={g} back={() => go("tasks")} />;
  return (
    <>
      <Title
        title={"Nhiệm vụ · " + p.id}
        sub={s.topics[p.topic].title + " · Mốc kết thúc " + fmt(p.end)}
      >
        <button
          className={mine ? "selected" : ""}
          onClick={() => setMine(!mine)}
        >
          Chỉ việc của tôi
        </button>
        {leader && <Badge tone="violet">Nhóm trưởng</Badge>}
        {leader && !p.summary && (
          <button className="primary" onClick={() => show(true)}>
            + Tạo nhiệm vụ
          </button>
        )}
      </Title>
      <section className="panel strip">
        <strong>Tiến độ dự án</strong>
        <Bar value={rate(p.tasks)} />
        {p.tasks.filter((t) => t.approved).length}/{p.tasks.length} nhiệm vụ
        hoàn thành
        <button
          className={"link " + (over ? "selected" : "")}
          onClick={() => filter(!over)}
        >
          <Badge tone="red">{p.tasks.filter(late).length} quá hạn</Badge>
        </button>
        <Badge tone="violet">
          {p.tasks.filter((t) => stage(t) === 2).length} chờ duyệt
        </Badge>
      </section>
      {p.summary && <Notice>Dự án đã kết thúc.</Notice>}
      <div className="board">
        {columns.map((name, index) => {
          const list = tasks.filter((t) => stage(t) === index);
          return (
            <div className="column" key={name}>
              <div className="between">
                <strong>{name}</strong>
                <Badge>{list.length}</Badge>
              </div>
              {list.map((t) => (
                <section
                  key={t.id}
                  className={"panel card " + (late(t) ? "overdue" : "")}
                >
                  <button
                    className="text task"
                    onClick={() => go("tasks/" + t.id)}
                  >
                    <div className="actions">
                      <Badge tone="violet">{t.id}</Badge>
                      {late(t) ? (
                        <Badge tone="red">Quá hạn</Badge>
                      ) : (
                        t.reports.length > 0 && (
                          <Badge tone={t.approved ? "green" : "blue"}>
                            {t.approved ? "Đã duyệt" : "Đã nộp BC"}
                          </Badge>
                        )
                      )}
                    </div>
                    <strong>{t.title}</strong>
                    <div className="between">
                      {t.owner ? (
                        <Person id={t.owner} sub="" />
                      ) : (
                        <small>Chưa giao</small>
                      )}
                      <small className="line">
                        <Clock />
                        {fmt(t.due).slice(0, 5)}
                      </small>
                    </div>
                  </button>
                  {!p.summary &&
                    !t.accepted &&
                    (!t.owner || user === t.owner) && (
                      <button
                        onClick={() =>
                          run((x) =>
                            editTask(x, g, user, t, { kind: "accept" }),
                          )
                        }
                      >
                        {t.owner ? "Tiếp nhận" : "Tự nhận nhiệm vụ"}
                      </button>
                    )}
                </section>
              ))}
            </div>
          );
        })}
      </div>
      <ProjectComments group={g} />
      {edit && <TaskEditor close={() => show(false)} />}
    </>
  );
}
function Detail({
  task: t,
  group: g,
  back,
}: {
  task: Task;
  group: string;
  back: () => void;
}) {
  const { user, s, leader, run } = useApp(),
    p = s.projects[g],
    active = !p.summary;
  const [editing, show] = useState(false),
    [report, index] = useState<number | null>(null);
  const owner = user === t.owner && t.accepted && active,
    reviewer = (leader || user === "gv") && active;
  const change = (a: TaskAction) => run((x) => editTask(x, g, user, t, a));
  const prev = report !== null ? t.reports[report] : undefined;
  return (
    <>
      <Title
        title={t.id + " · " + t.title}
        sub={p.id + " · Tuần " + t.week + " · " + t.position}
      >
        <Status task={t} />
        <button onClick={back}>← Quay lại</button>
        {leader && active && !t.approved && (
          <>
            <button onClick={() => show(true)}>Sửa</button>
            <button
              className="danger"
              disabled={!!t.reports.length}
              onClick={async () => {
                if (
                  confirm("Xóa nhiệm vụ " + t.id + "?") &&
                  (await change({ kind: "remove" }))
                )
                  back();
              }}
            >
              Xóa
            </button>
          </>
        )}
        {owner && (
          <button className="primary" onClick={() => index(-1)}>
            Nộp báo cáo
          </button>
        )}
      </Title>
      <div className="split">
        <div className="stack">
          <Panel title="Thông tin">
            <div className="grid">
              <div>
                <small>Người phụ trách</small>
                {people[t.owner] || "Chưa giao"} ·{" "}
                {t.accepted ? "Đã nhận" : "Chưa nhận"}
              </div>
              <div>
                <small>Hạn chót</small>
                {fmt(t.due)}
              </div>
            </div>
            {t.details}
            {user !== "gv" &&
              active &&
              !t.accepted &&
              (!t.owner || user === t.owner) && (
                <button onClick={() => change({ kind: "accept" })}>
                  {t.owner ? "Tiếp nhận" : "Tự nhận nhiệm vụ"}
                </button>
              )}
          </Panel>
          {owner && !t.approved && (
            <Panel title="Cập nhật tiến độ">
              <Form
                submit={(v) =>
                  change({
                    kind: "update",
                    status: v.status as TaskStatus,
                    note: v.note,
                    percent: v.percent ? +v.percent : undefined,
                  })
                }
              >
                <div className="grid">
                  <Field
                    name="status"
                    label="Trạng thái"
                    value={t.updates.at(-1)?.status ?? "Đang làm"}
                    options={{
                      "Cần làm": "Chưa thực hiện",
                      "Đang làm": "Đang thực hiện",
                      "Đã thực hiện": "Đã thực hiện",
                    }}
                  />
                  <Field
                    label="Tiến độ (%)"
                    type="number"
                    minimum={0}
                    limit={100}
                    required={false}
                    name="percent"
                  />
                </div>
                <Field
                  name="note"
                  label="Ghi chú và kết quả"
                  required={false}
                />
                <button>Lưu cập nhật</button>
              </Form>
            </Panel>
          )}
          <Panel title="Báo cáo nhiệm vụ">
            {!t.reports.length && <small>Chưa nộp báo cáo</small>}
            {t.reports.map((r, i) => (
              <div className="stack" key={i}>
                <strong>
                  {people[r.author]} · {r.commit}
                </strong>
                {r.body}
                {r.comments.map((v, j) => (
                  <small key={j}>{v}</small>
                ))}
                {r.approved ? (
                  <Badge tone="green">Đã duyệt báo cáo</Badge>
                ) : (
                  active && (
                    <div className="actions">
                      {r.author === user && (
                        <button onClick={() => index(i)}>Sửa báo cáo</button>
                      )}
                      {leader && (
                        <button
                          onClick={() =>
                            change({ kind: "review", index: i, text: "" })
                          }
                        >
                          Duyệt báo cáo
                        </button>
                      )}
                    </div>
                  )
                )}
                {reviewer && (
                  <Form
                    key={t.version}
                    submit={(v) =>
                      change({ kind: "comment", index: i, text: v.text })
                    }
                  >
                    <Field name="text" label="Nhận xét" />
                    <button>Gửi nhận xét</button>
                  </Form>
                )}
              </div>
            ))}
          </Panel>
        </div>
        <Panel title="Lịch sử">
          {t.history.map((h, i) => (
            <div key={i}>{h}</div>
          ))}
          {leader && stage(t) === 2 && active && (
            <button
              className="primary"
              onClick={() =>
                change({ kind: "approve", update: t.updates.at(-1)!.id })
              }
            >
              Duyệt hoàn thành
            </button>
          )}
        </Panel>
      </div>
      {editing && <TaskEditor task={t} close={() => show(false)} />}
      {report !== null && (
        <Modal
          title={prev ? "Sửa báo cáo" : "Nộp báo cáo"}
          close={() => index(null)}
        >
          <Form
            submit={async (v) => {
              if (
                await change({
                  kind: "report",
                  body: v.body,
                  commit: v.commit,
                  index: prev ? report : undefined,
                })
              )
                index(null);
            }}
          >
            <Field name="body" label="Kết quả" type="area" value={prev?.body} />
            <Field
              name="commit"
              label={"Commit chứa mã " + t.id}
              value={prev?.commit}
            />
            <Submit close={() => index(null)}>Lưu báo cáo</Submit>
          </Form>
        </Modal>
      )}
    </>
  );
}
export function Approvals() {
  const { s, user, g, run, go } = useApp(),
    p = s.projects[g];
  if (!p) return <Empty>Chưa có dự án</Empty>;
  const waiting = p.tasks.filter((t) => stage(t) === 2);
  return (
    <>
      <Title
        title="Duyệt hoàn thành"
        sub={waiting.length + " bản cập nhật đang chờ duyệt"}
      >
        <Badge tone="violet">Nhóm trưởng</Badge>
      </Title>
      <Panel>
        <Table
          headers={["Nhiệm vụ", "Người phụ trách", "Bản mới nhất", "Hạn", ""]}
          rows={waiting.map((t) => {
            const u = t.updates.at(-1)!;
            return [
              <button className="text" onClick={() => go("tasks/" + t.id)}>
                {t.id} · {t.title}
              </button>,
              <Person id={t.owner} />,
              <>
                {u.note || u.status}
                <small>
                  {u.time} · #{u.id}
                </small>
              </>,
              <Status task={t} />,
              <button
                className="primary"
                disabled={!!p.summary}
                onClick={() =>
                  run((x) =>
                    editTask(x, g, user, t, { kind: "approve", update: u.id }),
                  )
                }
              >
                Duyệt hoàn thành
              </button>,
            ];
          })}
        />
      </Panel>
      <Notice>
        Duyệt báo cáo và duyệt hoàn thành là hai thao tác riêng. Bấm tên nhiệm
        vụ để xem báo cáo và gửi nhận xét.
      </Notice>
    </>
  );
}
export function Progress() {
  const { s } = useApp(),
    groups = Object.entries(s.projects),
    tasks = groups.flatMap(([, p]) => p.tasks);
  const [g, pick] = useState(""),
    [id, view] = useState(""),
    [over, filter] = useState(false);
  const p: Project = s.projects[g],
    t = p?.tasks.find((x) => x.id === id);
  if (t) return <Detail group={g} task={t} back={() => view("")} />;
  const avg = mean(groups.flatMap(([, p]) => rate(p.tasks) ?? []));
  const headers = ["Nhóm", "Dự án", "Tiến độ (%)", "Hoàn thành", "Quá hạn"];
  const rows = groups.map(([k, x]) => [
    teamName(k),
    s.topics[x.topic].title,
    rate(x.tasks) ?? "—",
    x.tasks.filter((t) => t.approved).length + "/" + x.tasks.length,
    x.tasks.filter(late).length,
  ]);
  return (
    <>
      <Title title="Tiến độ dự án" sub={groups.length + " nhóm"}>
        <button onClick={() => excel("Tien-do", headers, rows)}>
          Xuất Excel
        </button>
      </Title>
      <Stats
        items={[
          ["Tiến độ trung bình", avg === null ? "—" : Math.round(avg) + "%"],
          ["Nhiệm vụ quá hạn", tasks.filter(late).length],
          [
            "Nhóm dưới 40%",
            groups.filter(([, x]) => (rate(x.tasks) ?? 100) < 40).length,
          ],
          ["Chờ duyệt", tasks.filter((t) => stage(t) === 2).length],
        ]}
      />
      <Panel title="Các nhóm">
        <Table
          headers={[...headers, ""]}
          rows={rows.map((row, i) => [
            row[0],
            row[1],
            <Bar value={rate(groups[i][1].tasks)} />,
            row[3],
            row[4],
            <button onClick={() => pick(groups[i][0])}>Chi tiết</button>,
          ])}
        />
      </Panel>
      {p && (
        <div className="split">
          <Panel
            title={teamName(g)}
            extra={
              <button
                className={over ? "selected" : ""}
                onClick={() => filter(!over)}
              >
                Quá hạn
              </button>
            }
          >
            <Table
              headers={["Nhiệm vụ", "Hạn", "Trạng thái"]}
              rows={p.tasks
                .filter((t) => !over || late(t))
                .map((t) => [
                  <button className="text" onClick={() => view(t.id)}>
                    {t.id} · {t.title}
                  </button>,
                  fmt(t.due),
                  <Status task={t} />,
                ])}
            />
          </Panel>
          <ProjectComments group={g} />
        </div>
      )}
    </>
  );
}
