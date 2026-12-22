import { useState } from "react";
import {
  Badge,
  Empty,
  Field,
  Form,
  Notice,
  Panel,
  Table,
  Title,
  type Values,
} from "../ui";
import { Dates, windowData } from "./Groups";
import {
  byNewest,
  dateTime,
  iso,
  local,
  open,
  useLive,
  useQuery,
  type WindowInfo,
} from "./workspace";

type Round = WindowInfo & { status: string };
type Review = {
  criteria: {
    id: string;
    name: string;
    weight: number;
    maxScore: number;
    required: boolean;
  }[];
  recipients: { id: string }[];
  submitted: { id: string; recipientId: string; comment: string }[];
  details: { formId: string; criterionId: string; score: number }[];
  forms: { senderId: string; recipientId: string; comment: string }[];
  results: {
    memberId: string;
    aggregateScore: number | null;
    receivedCount: number;
    expectedReviewCount: number;
  }[];
};
function NewReview() {
  const w = useLive();
  const [count, set] = useState(2);
  function create(v: Values) {
    const criteria = Array.from({ length: count }, (_, i) => ({
      name: v["name" + i],
      weight: +v["weight" + i],
      maxScore: +v.max,
      required: true,
    }));
    w.run(w.projectPath + "/reviews", { ...windowData(v), criteria });
  }
  return (
    <Panel title="Tạo đợt đánh giá">
      <Form submit={create}>
        <Dates />
        <Field
          label="Điểm tối đa mỗi tiêu chí"
          name="max"
          type="number"
          minimum={1}
          value={5}
        />
        {Array.from({ length: count }, (_, i) => (
          <div key={i} className="grid">
            <Field
              name={"name" + i}
              label={"Tiêu chí " + (i + 1)}
              value={["Chất lượng công việc", "Phối hợp nhóm"][i]}
            />
            <Field
              label="Trọng số tương đối"
              name={"weight" + i}
              type="number"
              minimum={1}
              value={1}
            />
          </div>
        ))}
        <div className="actions">
          <button type="button" onClick={() => set(count + 1)}>
            + Tiêu chí
          </button>
          <button
            type="button"
            disabled={count === 1}
            onClick={() => set(count - 1)}
          >
            Bớt tiêu chí
          </button>
          <button className="primary">Tạo đợt</button>
        </div>
      </Form>
    </Panel>
  );
}
function ReviewDetail({
  round: r,
  confirmed,
}: {
  round: Round;
  confirmed: boolean;
}) {
  const w = useLive();
  const path = "/reviews/" + r.id;
  const q = useQuery<Review>(path + (w.student ? "/form" : ""));
  const review = q?.data;
  if (!review) return <Notice>{q?.error || "Đang tải đánh giá…"}</Notice>;
  const receiving = w.active && open(r) && r.status === "OPEN";
  const label =
    r.status === "CONFIRMED"
      ? "Đã chốt"
      : r.status === "AGGREGATED"
        ? "Đã tổng hợp"
        : receiving
          ? "Đang mở"
          : Date.parse(r.closedAt) < Date.now()
            ? "Đã đóng"
            : "Chưa mở";
  return (
    <Panel
      title={dateTime(r.openedAt) + " – " + dateTime(r.closedAt)}
      extra={<Badge tone="purple">{label}</Badge>}
    >
      {w.teacher ? (
        <>
          <div>
            {review.criteria.map((c) => c.name + " × " + c.weight).join(" · ")}
          </div>
          <Table
            headers={["Thành viên", "Phiếu đã gửi", "Phiếu nhận", "Điểm / 10"]}
            rows={w.members.map((m) => {
              const result = review.results.find(
                (x) => x.memberId === m.member_id,
              );
              return [
                m.full_name,
                review.forms.filter((f) => f.senderId === m.member_id).length,
                review.forms.filter((f) => f.recipientId === m.member_id)
                  .length +
                  " / " +
                  (w.members.length - 1),
                result?.aggregateScore ?? "—",
              ];
            })}
          />
          {w.active && receiving && (
            <button
              onClick={() => {
                if (confirm("Đóng đợt và ngừng nhận phiếu?"))
                  w.run(path + "/close");
              }}
            >
              Đóng đợt
            </button>
          )}
          {w.active &&
            r.status === "OPEN" &&
            Date.parse(r.closedAt) <= Date.now() && (
              <button
                className="primary"
                onClick={() => w.run(path + "/aggregate")}
              >
                Tổng hợp đánh giá
              </button>
            )}
          {w.active &&
            r.status === "AGGREGATED" &&
            !confirmed &&
            (review.results.some((x) => x.aggregateScore === null) ? (
              <Notice tone="yellow">
                Thiếu điểm đánh giá. Hãy tạo đợt mới trước khi chốt.
              </Notice>
            ) : (
              <button
                className="primary"
                onClick={() => {
                  if (confirm("Dùng kết quả đợt này để tổng kết?"))
                    w.run(path + "/confirm");
                }}
              >
                Chốt kết quả
              </button>
            ))}
        </>
      ) : (
        review.recipients.map((m) => {
          const form = review.submitted.find((x) => x.recipientId === m.id);
          function send(v: Values) {
            const row = {
              recipient: m.id,
              comment: v.comment,
              scores: Object.fromEntries(
                review!.criteria
                  .filter((c) => v[c.id])
                  .map((c) => [c.id, +v[c.id]]),
              ),
            };
            w.run(path + "/form", form ? row : [row], form ? "PUT" : "POST");
          }
          return (
            <Form key={m.id + form?.id} submit={send}>
              <div className="between">
                <strong>{w.name(m.id)}</strong>
                <Badge>{form ? "Đã gửi" : "Chưa gửi"}</Badge>
              </div>
              <fieldset
                style={{ border: 0, padding: 0, minWidth: 0 }}
                className="grid"
                disabled={!receiving}
              >
                {review.criteria.map((c) => (
                  <Field
                    key={c.id}
                    label={
                      c.name +
                      " · Tối đa " +
                      c.maxScore +
                      " · Trọng số " +
                      c.weight
                    }
                    name={c.id}
                    type="number"
                    step={0.01}
                    minimum={0}
                    limit={c.maxScore}
                    required={c.required}
                    value={
                      review.details.find(
                        (d) => d.formId === form?.id && d.criterionId === c.id,
                      )?.score
                    }
                  />
                ))}
                <Field
                  label="Nhận xét"
                  name="comment"
                  type="area"
                  required={false}
                  value={form?.comment ?? ""}
                />
              </fieldset>
              {receiving && (
                <button className="primary">
                  {form ? "Cập nhật phiếu" : "Gửi đánh giá"}
                </button>
              )}
            </Form>
          );
        })
      )}
    </Panel>
  );
}
export function Reviews() {
  const w = useLive();
  const q = useQuery<Round[]>(w.projectPath + "/reviews");
  const rounds = q?.data?.slice().sort(byNewest);
  const confirmed = !!rounds?.some((r) => r.status === "CONFIRMED");
  return (
    <>
      <Title title="Đánh giá chéo" sub={w.topicName(w.project)} />
      {!rounds ? (
        <Notice>{q?.error || "Đang tải…"}</Notice>
      ) : (
        <>
          {w.teacher &&
            w.active &&
            !confirmed &&
            !rounds.some(
              (r) => r.status === "OPEN" && Date.parse(r.closedAt) > Date.now(),
            ) && <NewReview />}
          {!rounds.length && w.student && <Empty>Chưa có đợt đánh giá.</Empty>}
          {rounds.map((r) => (
            <ReviewDetail key={r.id} round={r} confirmed={confirmed} />
          ))}
        </>
      )}
    </>
  );
}

type Grade = { id: string; memberId: string; totalScore: number };
type Part = {
  id: string;
  individualGradeId: string;
  type: string;
  value: number;
};
type Appeal = {
  id: string;
  senderId: string;
  content: string;
  status: string;
  result: string;
};
type Details = {
  report: { version: number };
  grades: Grade[];
  parts: Part[];
  grade: Grade;
  components: Part[];
  appeals: Appeal[];
  changes: {
    componentId: string;
    reason: string;
    oldScore: number;
    newScore: number;
    at: string;
  }[];
};
const labels: Record<string, string> = {
  PROGRESS: "Tiến độ",
  TEAMWORK: "Làm việc nhóm",
  PEER: "Đánh giá chéo",
  TEAM: "Điểm nhóm",
};
function Adjustment({
  parts,
  version,
  appeal,
}: {
  parts: Part[];
  version: number;
  appeal?: Appeal;
}) {
  const w = useLive();
  const [part, select] = useState("");
  function submit(v: Values) {
    const change = part
      ? { component: part, score: +v.score, reason: v.reason, version }
      : undefined;
    if (appeal)
      w.run("/appeals/" + appeal.id + "/resolve", { result: v.result, change });
    else
      w.run(
        "/final-reports/" + w.board.reports[0].id + "/scores",
        change,
        "PUT",
      );
  }
  return (
    <Form submit={submit}>
      <label>
        Điểm thành phần
        <select
          required={!appeal}
          value={part}
          onChange={(e) => select(e.target.value)}
        >
          <option value="">
            {appeal ? "Giữ nguyên điểm" : "Chọn thành phần"}
          </option>
          {parts.map((p) => (
            <option key={p.id} value={p.id}>
              {labels[p.type]} · {p.value}
            </option>
          ))}
        </select>
      </label>
      {part && (
        <>
          <Field
            name="score"
            label="Điểm mới"
            minimum={0}
            limit={10}
            step={0.01}
            type="number"
          />
          <Field name="reason" label="Lý do thay đổi" />
        </>
      )}
      {appeal && <Field name="result" label="Kết luận phúc khảo" type="area" />}
      <button className="primary">
        {appeal ? "Trả lời phúc khảo" : "Lưu điều chỉnh"}
      </button>
    </Form>
  );
}
export function Grades() {
  const w = useLive();
  const report = w.board.reports[0];
  const path = report ? "/final-reports/" + report.id : "";
  const q = useQuery<Details>(
    report ? path + (w.student ? "/mine" : "") : undefined,
  );
  const data = q?.data;
  if (!report)
    return w.teacher && w.active ? (
      <Panel title="Tổng kết dự án">
        <Notice>
          Điểm mẫu gồm 40% tiến độ cá nhân, 30% làm việc nhóm và 30% đánh giá
          chéo. Cần có nhiệm vụ cá nhân và kết quả đánh giá đã chốt. Sau khi
          tổng kết, dự án sẽ khóa cập nhật.
        </Notice>
        <Form
          submit={(v) => {
            if (confirm("Kết thúc dự án và tạo bảng điểm?"))
              w.run(
                w.projectPath + "/finish",
                Object.fromEntries(
                  w.members.map((m) => [m.member_id, +v[m.member_id]]),
                ),
              );
          }}
        >
          {w.members.map((m) => (
            <Field
              key={m.member_id}
              name={m.member_id}
              label={m.full_name + " · Điểm làm việc nhóm / 10"}
              type="number"
              minimum={0}
              limit={10}
              step={0.01}
            />
          ))}
          <button className="primary">Kết thúc và tổng kết</button>
        </Form>
      </Panel>
    ) : (
      <Empty>Giảng viên chưa công bố kết quả.</Empty>
    );
  if (!data) return <Notice>{q?.error || "Đang tải điểm…"}</Notice>;
  const grades = w.teacher ? data.grades : [data.grade];
  const parts = w.teacher ? data.parts : data.components;
  const components = (g: Grade) =>
    parts.filter((p) => p.individualGradeId === g.id || !p.individualGradeId);
  return (
    <>
      <Title
        title="Kết quả học phần"
        sub={
          report.published_at
            ? "Công bố ngày " + dateTime(report.published_at)
            : "Bản nháp · Chỉ giảng viên nhìn thấy"
        }
      >
        {w.teacher &&
          ["pdf", "xlsx"].map((ext) => (
            <button
              key={ext}
              onClick={() =>
                w.download(path + "/export?format=" + ext, "Bang-diem." + ext)
              }
            >
              Xuất {ext.toUpperCase()}
            </button>
          ))}
      </Title>
      <Panel title="Bảng điểm">
        <Table
          headers={[
            "Sinh viên",
            "Thành phần",
            "Tổng kết",
            ...(w.teacher ? ["Điều chỉnh"] : []),
          ]}
          rows={grades.map((g) => [
            w.name(g.memberId),
            components(g).map((p) => (
              <div key={p.id}>
                {labels[p.type]} · {p.value}
              </div>
            )),
            <b>{g.totalScore}</b>,
            ...(w.teacher
              ? [
                  <details>
                    <summary>Sửa điểm</summary>
                    <Adjustment
                      key={data.report.version}
                      parts={components(g)}
                      version={data.report.version}
                    />
                  </details>,
                ]
              : []),
          ])}
        />
        {w.teacher && !report.published_at && (
          <Form
            submit={(v) =>
              w.run(
                path +
                  "/publish?version=" +
                  data.report.version +
                  "&until=" +
                  encodeURIComponent(iso(v.until)),
              )
            }
          >
            <Field
              label="Hạn phúc khảo"
              name="until"
              type="datetime-local"
              value={local(undefined, 7)}
            />
            <button className="primary">Công bố tạm thời</button>
          </Form>
        )}
      </Panel>
      {report.published_at && (
        <Panel title="Phúc khảo">
          {report.appeal_until && (
            <Notice>Hạn gửi yêu cầu · {dateTime(report.appeal_until)}</Notice>
          )}
          {w.student &&
            (!report.appeal_until ||
              Date.parse(report.appeal_until) > Date.now()) && (
              <Form
                key={data.appeals.length}
                submit={(v) => w.run(path + "/appeals", v.text)}
              >
                <Field label="Lý do phúc khảo" name="text" type="area" />
                <button>Gửi yêu cầu</button>
              </Form>
            )}
          {data.appeals.map((a) => (
            <div key={a.id} className="card">
              <strong>{w.name(a.senderId)}</strong>
              {a.content}
              <small>{a.result || "Chờ xử lý"}</small>
              {w.teacher && a.status === "OPEN" && (
                <Adjustment
                  appeal={a}
                  parts={parts.filter(
                    (p) =>
                      p.individualGradeId ===
                      grades.find((g) => g.memberId === a.senderId)?.id,
                  )}
                  version={data.report.version}
                />
              )}
            </div>
          ))}
        </Panel>
      )}
      {w.teacher && data.changes.length > 0 && (
        <Panel title="Lịch sử điều chỉnh">
          <Table
            headers={[
              "Thời gian",
              "Thành phần",
              "Điểm cũ",
              "Điểm mới",
              "Lý do",
            ]}
            rows={data.changes.map((c) => [
              dateTime(c.at),
              labels[parts.find((p) => p.id === c.componentId)?.type ?? ""],
              c.oldScore,
              c.newScore,
              c.reason,
            ])}
          />
        </Panel>
      )}
    </>
  );
}
