import { useState } from "react";
import {
  Field,
  Form,
  Notice,
  Panel,
  Table,
  Badge,
  Title,
  Empty,
  type Values,
} from "../ui";
import { roles } from "../domain";
import {
  dateTime,
  local,
  iso,
  open,
  useLive,
  useQuery,
  type Application,
} from "./workspace";
import { enc, explain } from "./api";

type ProfileData = {
  profile: { skills: string[]; experience: string };
  grades: {
    courseCode: string;
    semester: string;
    score: number;
    credits: number;
  }[];
  evidence: { description: string; verificationStatus: string }[];
};
export function Profile() {
  const w = useLive();
  const q = useQuery<ProfileData>(w.me.has_profile ? "/profile" : undefined);
  if (!w.me.has_profile)
    return <Notice>Quản lý cần khởi tạo hồ sơ cho học phần này.</Notice>;
  if (!q?.data) return <Notice>{q?.error || "Đang tải hồ sơ…"}</Notice>;
  const { profile, grades, evidence } = q.data;
  return (
    <>
      <Title title="Hồ sơ năng lực" sub={w.me.full_name}>
        <button onClick={() => w.run("/profile/sync")}>Đồng bộ điểm</button>
      </Title>
      <div className="grid">
        <Panel title="Kỹ năng & kinh nghiệm">
          <Form
            submit={(v) =>
              w.run(
                "/profile",
                {
                  skills: v.skills
                    .split(",")
                    .map((s) => s.trim())
                    .filter(Boolean),
                  experience: v.experience,
                },
                "PUT",
              )
            }
          >
            <Field
              label="Kỹ năng, cách nhau bằng dấu phẩy"
              name="skills"
              value={profile.skills.join(", ")}
            />
            <Field
              label="Kinh nghiệm"
              name="experience"
              type="area"
              required={false}
              value={profile.experience ?? ""}
            />
            <button className="primary">Lưu hồ sơ</button>
          </Form>
        </Panel>
        <Panel title="Điểm học tập">
          <Table
            headers={["Học phần", "Học kỳ", "Tín chỉ", "Điểm"]}
            rows={grades.map((g) => [
              g.courseCode,
              g.semester,
              g.credits,
              g.score,
            ])}
          />
        </Panel>
      </div>
      <Panel title="Minh chứng kỹ năng">
        <Form
          key={evidence.length}
          submit={(_, data) => w.run("/profile/evidence", data)}
        >
          <div className="grid">
            <Field
              name="file"
              type="file"
              label="Tệp minh chứng (tối đa 8 MB)"
            />
            <Field name="description" label="Mô tả" />
          </div>
          <button>Tải lên</button>
        </Form>
        <Table
          headers={["Minh chứng", "Trạng thái"]}
          rows={evidence.map((e) => [
            e.description,
            e.verificationStatus === "VERIFIED"
              ? "Đã xác minh"
              : "Chờ xác minh",
          ])}
        />
      </Panel>
    </>
  );
}
export function Dates() {
  return (
    <div className="grid">
      <Field
        label="Bắt đầu"
        name="from"
        type="datetime-local"
        value={local()}
      />
      <Field
        label="Kết thúc"
        name="until"
        type="datetime-local"
        value={local(undefined, 7)}
      />
    </div>
  );
}
export const windowData = (v: Values) => ({
  from: iso(v.from),
  until: iso(v.until),
});
function Manage() {
  const w = useLive();
  const [ai, setAi] = useState<{
    loading?: boolean;
    items?: string[];
    error?: string;
  }>({});
  async function loadSuggestions() {
    setAi({ loading: true });
    try {
      const items = await w.api<string[]>(w.roundPath + "/suggestions");
      setAi({ items });
    } catch (e) {
      setAi({ error: explain(e) });
    }
  }
  const list = useQuery<{ id: string; status: string }[]>(
    w.roundPath ? w.roundPath + "/plans" : undefined,
  );
  const draft = list?.data?.find((p) => p.status === "DRAFT");
  const plan = useQuery<{
    plan: { id: string; version: number };
    allocations: {
      registrationId: string;
      proposedTeam: string | null;
      proposedRole: string;
    }[];
    registrations: { id: string; studentId: string }[];
  }>(draft ? "/plans/" + enc(draft.id) : undefined);
  const data = plan?.data;
  const names = [
    ...new Set(data?.allocations.map((a) => a.proposedTeam).filter(Boolean)),
  ];
  return (
    <>
      <Panel
        title="Quản lý học phần"
        extra={
          <button onClick={() => w.run(w.coursePath + "/profiles")}>
            Khởi tạo và đồng bộ hồ sơ
          </button>
        }
      >
        <details open={!w.round}>
          <summary>Mở đợt phân nhóm mới</summary>
          <Form
            submit={(v) =>
              w.run(w.coursePath + "/rounds", {
                ...windowData(v),
                size: +v.size,
              })
            }
          >
            <Dates />
            <Field
              label="Số thành viên mỗi nhóm"
              name="size"
              type="number"
              minimum={2}
              value={2}
            />
            <button className="primary">Mở đợt</button>
          </Form>
        </details>
      </Panel>
      {w.round && !w.finalized && (
        <Panel
          title={"Đã đăng ký · " + w.entries.length}
          extra={
            <div className="actions">
              <button
                type="button"
                disabled={!w.entries.length || ai.loading}
                onClick={loadSuggestions}
              >
                {ai.loading ? "Đang phân tích…" : "Gợi ý phân nhóm (AI)"}
              </button>
              <button
                className="primary"
                disabled={!w.entries.length}
                onClick={() => {
                  if (!draft || confirm("Thay thế phương án đang chỉnh sửa?"))
                    w.run(w.roundPath + "/plans");
                }}
              >
                {draft ? "Ghép lại" : "Gợi ý ghép nhóm"}
              </button>
            </div>
          }
        >
          <Form
            submit={(v) =>
              w.run(w.roundPath + "/criteria?size=" + v.size, undefined, "PUT")
            }
          >
            <div className="actions">
              <Field
                name="size"
                type="number"
                value={w.round.criteria.size}
                minimum={2}
                label="Quy mô"
              />
              <button>Lưu quy mô</button>
            </div>
          </Form>
          {(list?.error || plan?.error || ai.error) && (
            <Notice tone="red">{list?.error || plan?.error || ai.error}</Notice>
          )}
          {ai.items && ai.items.length > 0 && (
            <Notice>
              <strong>Gợi ý phân nhóm (AI):</strong>
              <ul style={{ margin: "6px 0 0 18px", padding: 0 }}>
                {ai.items.map((item, idx) => (
                  <li key={idx}>{item}</li>
                ))}
              </ul>
            </Notice>
          )}
          {data ? (
            <Form
              key={data.plan.id + data.plan.version}
              submit={(v) =>
                w.run(
                  "/plans/" + data.plan.id + "?version=" + data.plan.version,
                  Object.fromEntries(
                    Object.entries(v).map(([k, x]) => [k, x || null]),
                  ),
                  "PATCH",
                )
              }
            >
              <Notice>
                Nhập cùng tên để xếp chung nhóm. Để trống nếu cần chờ ghép. Lưu
                phương án trước khi chốt.
              </Notice>
              <Table
                headers={["Thành viên", "Vai trò", "Nhóm"]}
                rows={data.allocations.map((a) => [
                  w.entries.find(
                    (x) =>
                      x.student_id ===
                      data.registrations.find((y) => y.id === a.registrationId)
                        ?.studentId,
                  )?.full_name,
                  a.proposedRole,
                  <input
                    aria-label="Tên nhóm"
                    name={a.registrationId}
                    defaultValue={
                      a.proposedTeam && /^[a-f0-9-]{36}$/i.test(a.proposedTeam)
                        ? "Nhóm " + (names.indexOf(a.proposedTeam) + 1)
                        : (a.proposedTeam ?? "")
                    }
                  />,
                ])}
              />
              <button>Lưu phương án</button>
              <button
                type="button"
                className="primary"
                onClick={(e) => {
                  const form = e.currentTarget.form!;
                  const values = new FormData(form);
                  if (
                    data.allocations.some(
                      (a) =>
                        String(values.get(a.registrationId)).trim() !==
                        (a.proposedTeam ?? ""),
                    )
                  ) {
                    form.requestSubmit();
                    return;
                  }
                  if (confirm("Chốt phương án và khóa đăng ký?"))
                    w.run(
                      "/plans/" +
                        data.plan.id +
                        "/finalize?version=" +
                        data.plan.version,
                      {},
                    );
                }}
              >
                {names.some((n) => n && /^[a-f0-9-]{36}$/i.test(n))
                  ? "Lưu tên nhóm trước khi chốt"
                  : "Chốt nhóm"}
              </button>
            </Form>
          ) : (
            <Table
              headers={["Sinh viên", "Vai trò", "Nguyện vọng"]}
              rows={w.entries.map((e) => [
                e.full_name,
                e.preferred_role,
                e.preference,
              ])}
            />
          )}
        </Panel>
      )}
    </>
  );
}
function Choice({ apply }: { apply: (body: object) => void }) {
  const w = useLive();
  const [proposal, set] = useState(false);
  return (
    <Form
      submit={(v) =>
        apply(proposal ? { proposal: v.content } : { topicId: v.topic })
      }
    >
      {w.topicWindow?.allowProposals && (
        <div className="actions">
          <button
            type="button"
            className={!proposal ? "selected" : ""}
            onClick={() => set(false)}
          >
            Chọn từ danh mục
          </button>
          <button
            type="button"
            className={proposal ? "selected" : ""}
            onClick={() => set(true)}
          >
            Đề xuất riêng
          </button>
        </div>
      )}
      {proposal ? (
        <Field type="area" name="content" label="Nội dung đề xuất" />
      ) : (
        <Field
          name="topic"
          label="Đề tài"
          options={Object.fromEntries(w.topics.map((t) => [t.id, t.name]))}
        />
      )}
      <button disabled={!proposal && !w.topics.length} className="primary">
        Gửi đăng ký nhóm và đề tài
      </button>
    </Form>
  );
}
function Student() {
  const w = useLive();
  const [role, set] = useState(w.mine?.preferred_role ?? roles[0]);
  const editable = !w.finalized && open(w.round);
  const a = w.own;
  const members = w.entries.filter((e) => e.application_id === a?.id);
  const choices = w.applications.filter(
    (x) =>
      x !== a &&
      w.entries.filter((e) => e.application_id === x.id).length <
        w.round.criteria.size,
  );
  if (!w.me.has_profile)
    return <Notice>Chờ quản lý học phần khởi tạo hồ sơ.</Notice>;
  return (
    <>
      {!a && !editable && !w.finalized && (
        <Notice>
          Đợt đang ngoài thời gian đăng ký.{" "}
          {w.mine ? "Đã ghi nhận nguyện vọng của bạn." : ""}
        </Notice>
      )}
      {!a && editable && (
        <Panel title={w.mine ? "Sửa nguyện vọng" : "Đăng ký tham gia"}>
          <label>
            Vai trò mong muốn
            <select value={role} onChange={(e) => set(e.target.value)}>
              {roles.map((r) => (
                <option key={r}>{r}</option>
              ))}
            </select>
          </label>
          <Form
            submit={(v) =>
              w.run(
                w.roundPath + "/registration",
                { role, preference: v.preference, topicId: v.topic || null },
                w.mine ? "PUT" : "POST",
              )
            }
          >
            <Field
              name="topic"
              label="Đề tài quan tâm"
              required={false}
              options={{
                "": "Không giới hạn",
                ...Object.fromEntries(w.topics.map((t) => [t.id, t.name])),
              }}
              value={w.mine?.preferred_topic_id ?? ""}
            />
            <Field
              label="Nguyện vọng"
              name="preference"
              value={w.mine?.preference ?? ""}
              required={false}
            />
            <button className="primary">
              {w.mine ? "Lưu nguyện vọng" : "Đăng ký cá nhân"}
            </button>
          </Form>
          {!w.mine && open(w.topicWindow) && (
            <details>
              <summary>Hoặc tạo đơn nhóm để người khác tham gia</summary>
              <Choice
                apply={(choice) =>
                  w.run(w.roundPath + "/applications", {
                    roles: { [w.me.student_id!]: role },
                    choice,
                  })
                }
              />
            </details>
          )}
        </Panel>
      )}
      {a && (
        <Panel
          title={a.name || "Đơn nhóm của tôi"}
          extra={<Badge tone="purple">{w.topicName(a)}</Badge>}
        >
          <Table
            headers={["Sinh viên", "Chuyên môn", "Vai trò", "Đại diện"]}
            rows={members.map((e) => [
              e.full_name,
              e.preferred_role,
              e.team_role === "LEADER" ? "Nhóm trưởng" : "Thành viên",
              a.sender_id === e.student_id ? "Có" : "—",
            ])}
          />
          {a.team_id && !members.some((m) => m.team_role === "LEADER") && (
            <Form
              submit={(v) => {
                if (confirm("Ghi nhận lựa chọn chung của nhóm?"))
                  w.run(
                    "/teams/" + a.team_id + "/leader?student=" + enc(v.student),
                  );
              }}
            >
              <Field
                label="Nhóm trưởng do các thành viên thống nhất"
                name="student"
                options={Object.fromEntries(
                  members.map((m) => [m.student_id, m.full_name]),
                )}
              />
              <button className="primary">Xác nhận nhóm trưởng</button>
            </Form>
          )}
          {!a.sender_id && a.status && (
            <button
              onClick={() => w.run("/applications/" + a.id + "/representative")}
            >
              Xác nhận làm đại diện mới
            </button>
          )}
          {!a.status && open(w.topicWindow) && (
            <Choice
              apply={(v) => w.run("/applications/" + a.id + "/choice", v)}
            />
          )}
          {a.status && (
            <Badge tone="blue">{states[a.status] || a.status}</Badge>
          )}
          <Proposal a={a} />
        </Panel>
      )}
      {w.finalized && !a?.team_id && (
        <Notice>
          {w.mine
            ? "Bạn đang trong danh sách chờ."
            : "Bạn chưa đăng ký trong đợt đã chốt."}
        </Notice>
      )}
      {w.mine && editable && choices.length > 0 && (
        <Panel title="Nhóm còn chỗ">
          <Table
            headers={["Thành viên", "Đề tài", ""]}
            rows={choices.map((x) => [
              w.entries
                .filter((e) => e.application_id === x.id)
                .map((e) => e.full_name)
                .join(", "),
              w.topicName(x),
              <button
                onClick={() => {
                  if (!a || confirm("Rời đơn hiện tại và chuyển nhóm?"))
                    w.run(
                      w.roundPath + "/application/" + x.id,
                      undefined,
                      "PUT",
                    );
                }}
              >
                {a ? "Chuyển nhóm" : "Tham gia"}
              </button>,
            ])}
          />
        </Panel>
      )}
    </>
  );
}
export function Groups() {
  const w = useLive();
  return (
    <>
      <Title
        title={w.manager ? "Phân nhóm" : "Đăng ký nhóm"}
        sub={
          w.round
            ? dateTime(w.round.openedAt) +
              " – " +
              dateTime(w.round.closedAt) +
              " · " +
              w.round.criteria.size +
              " người / nhóm"
            : "Chưa mở đợt đăng ký"
        }
      >
        {w.finalized && <Badge tone="green">Đã chốt nhóm</Badge>}
      </Title>
      {w.manager ? (
        <>
          <Manage />
          {w.finalized && <Applications />}
        </>
      ) : w.round ? (
        <Student />
      ) : (
        <Empty>Chờ quản lý mở đợt phân nhóm.</Empty>
      )}
    </>
  );
}
function Proposal({ a }: { a: Application }) {
  const w = useLive();
  if (!a.proposal_id) return null;
  const path = "/proposals/" + a.proposal_id;
  return (
    <>
      {a.feedback && <Notice>{a.feedback}</Notice>}
      {w.teacher && a.status === "SUBMITTED" && (
        <Form
          submit={(v) =>
            w.run(path + "/feedback?decision=" + v.decision, v.feedback)
          }
        >
          <Field
            name="decision"
            label="Quyết định"
            options={{ APPROVED: "Chấp nhận", REJECTED: "Yêu cầu sửa" }}
          />
          <Field name="feedback" label="Phản hồi" />
          <button>Gửi phản hồi</button>
        </Form>
      )}
      {a.sender_id === w.me.student_id &&
        a.status === "REJECTED" &&
        open(w.topicWindow) && (
          <>
            <Form submit={(v) => w.run(path, v.content, "PUT")}>
              <Field
                name="content"
                type="area"
                label="Cập nhật đề xuất"
                value={a.content}
              />
              <button>Gửi lại</button>
            </Form>
            <Form submit={(v) => w.run(path + "/switch?topic=" + v.topic)}>
              <Field
                name="topic"
                label="Đổi sang đề tài có sẵn"
                options={Object.fromEntries(
                  w.topics.map((t) => [t.id, t.name]),
                )}
              />
              <button>Đổi đề tài</button>
            </Form>
          </>
        )}
    </>
  );
}
const states: Record<string, string> = {
  SUBMITTED: "Đang chờ duyệt",
  SELECTED: "Đã chọn",
  APPROVED: "Đề xuất được duyệt",
  FINAL: "Đã chốt đề tài",
  REJECTED: "Cần sửa",
};
function Applications() {
  const w = useLive();
  return (
    <>
      {w.applications.map((a, i) => (
        <Panel
          key={a.id}
          title={(a.name || "Đơn " + (i + 1)) + " · " + w.topicName(a)}
          extra={<Badge tone="purple">{states[a.status] || "Chờ chọn"}</Badge>}
        >
          {w.entries
            .filter((e) => e.application_id === a.id)
            .map(
              (e) =>
                e.full_name +
                (e.student_id === a.sender_id ? " (đại diện)" : ""),
            )
            .join(", ")}
          {!a.sender_id && a.status && (
            <Notice>Chờ thành viên xác nhận đại diện mới.</Notice>
          )}
          <Proposal a={a} />
          {w.teacher &&
            a.sender_id &&
            ["APPROVED", "SELECTED"].includes(a.status) && (
              <button
                className="primary"
                onClick={() => w.run("/applications/" + a.id + "/finalize")}
              >
                Chốt đề tài
              </button>
            )}
          {w.teacher && a.project_status === "ACTIVE" && (
            <details>
              <summary>Đổi đề tài dự án</summary>
              <Form
                submit={(v) =>
                  w.run(
                    "/projects/" + a.project_id + "/topic?topic=" + v.topic,
                    undefined,
                    "PUT",
                  )
                }
              >
                <Field
                  name="topic"
                  label="Đề tài thay thế"
                  options={Object.fromEntries(
                    w.topics.map((t) => [t.id, t.name]),
                  )}
                />
                <button>Cập nhật</button>
              </Form>
            </details>
          )}
        </Panel>
      ))}
    </>
  );
}
export function Topics() {
  const w = useLive();
  if (!w.round) return <Empty>Chưa có đợt phân nhóm.</Empty>;
  return (
    <>
      <Title
        title="Đề tài & dự án"
        sub={
          w.topicWindow
            ? "Hạn đăng ký · " + dateTime(w.topicWindow.closedAt)
            : "Chưa mở đăng ký đề tài"
        }
      >
        {w.teacher && open(w.topicWindow) && (
          <button
            onClick={() => {
              if (confirm("Đóng đợt đăng ký đề tài?"))
                w.run(w.catalogPath + "/close");
            }}
          >
            Đóng đợt
          </button>
        )}
      </Title>
      {w.teacher &&
        (!w.topicWindow ? (
          <Panel title="Mở đăng ký đề tài">
            <Form
              submit={(v) =>
                w.run(w.roundPath + "/topic-rounds", {
                  ...windowData(v),
                  allowProposals: v.allow === "1",
                })
              }
            >
              <Dates />
              <Field
                name="allow"
                label="Đề xuất của sinh viên"
                options={{ "1": "Cho phép", "2": "Chỉ chọn trong danh mục" }}
              />
              <button className="primary">Mở đăng ký</button>
            </Form>
          </Panel>
        ) : (
          <Panel title="Thêm đề tài">
            <Form
              key={w.topics.length}
              submit={(v) =>
                w.run(w.catalogPath + "/topics", { ...v, limit: +v.limit })
              }
            >
              <div className="grid">
                <Field name="name" label="Tên đề tài" />
                <Field
                  name="limit"
                  type="number"
                  minimum={1}
                  value={1}
                  label="Số nhóm tối đa"
                />
              </div>
              <Field name="requirements" label="Yêu cầu" />
              <button className="primary">Thêm đề tài</button>
            </Form>
          </Panel>
        ))}
      <Panel title="Danh mục đề tài">
        <Table
          headers={["Tên đề tài", "Yêu cầu", "Số nhóm tối đa"]}
          rows={w.topics.map((t) => [
            t.name,
            w.teacher ? (
              <Form submit={(v) => w.run("/topics/" + t.id, v, "PUT")}>
                <input
                  aria-label="Yêu cầu"
                  name="requirements"
                  required
                  defaultValue={t.requirements}
                />
                <button>Lưu</button>
              </Form>
            ) : (
              t.requirements
            ),
            t.teamLimit,
          ])}
        />
      </Panel>
      {w.student ? (
        <button onClick={() => w.go("register")}>Đến đăng ký nhóm</button>
      ) : (
        <Applications />
      )}
    </>
  );
}
