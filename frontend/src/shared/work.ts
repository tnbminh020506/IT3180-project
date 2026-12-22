import {
  check,
  day,
  isLeader,
  members,
  people,
  stamp,
  type State,
  type Task,
  type TaskStatus,
  type Round,
  type Ballot,
  mean,
} from "./domain.ts";
export const columns = ["Cần làm", "Đang làm", "Chờ duyệt", "Hoàn thành"];
export function stage(t: Task) {
  const status = t.updates.at(-1)?.status;
  return t.approved !== undefined
    ? 3
    : status === "Đã thực hiện"
      ? 2
      : status === "Đang làm"
        ? 1
        : 0;
}
export const late = (t: Task) => stage(t) !== 3 && t.due < day();
export const rate = (tasks: Task[]) =>
  tasks.length
    ? Math.round(
        (100 * tasks.filter((t) => stage(t) === 3).length) / tasks.length,
      )
    : null;
export type Details = Pick<
  Task,
  "title" | "position" | "owner" | "week" | "due" | "details"
>;
export type TaskAction =
  | { kind: "save"; data: Details }
  | { kind: "accept" | "remove" }
  | { kind: "update"; status: TaskStatus; note: string; percent?: number }
  | { kind: "approve"; update: number }
  | { kind: "report"; body: string; commit: string; index?: number }
  | { kind: "comment" | "review"; index: number; text: string };
export function editTask(
  s: State,
  g: string,
  user: string,
  ref: Pick<Task, "id" | "version"> | undefined,
  a: TaskAction,
) {
  const p = s.projects[g];
  check(p && !p.summary, "Không có dự án đang thực hiện.");
  const leader = members(s, g).includes(user) && isLeader(s, user);
  const member = members(s, g).includes(user);
  const log = people[user] + " · " + stamp();
  if (a.kind === "save") {
    check(leader, "Chỉ nhóm trưởng được lập kế hoạch.");
    const d = a.data;
    check(
      d.title.trim() &&
        d.position.trim() &&
        Number.isInteger(d.week) &&
        d.week > 0,
      "Thiếu tên, vị trí hoặc tuần.",
    );
    check(
      d.due && d.due <= p.end && d.due <= s.courseEnd,
      "Hạn chót vượt mốc kết thúc dự án hoặc học phần.",
    );
    check(
      !d.owner || members(s, g).includes(d.owner),
      "Người được giao phải thuộc nhóm.",
    );
    if (!ref) {
      p.tasks.push({
        ...d,
        id: "TM-" + p.next++,
        version: 1,
        accepted: false,
        history: ["Tạo nhiệm vụ · " + log],
        reports: [],
        updates: [],
      });
      return;
    }
  }
  const t = p.tasks.find((t) => t.id === ref?.id);
  check(
    t && t.version === ref?.version,
    "Bản nhiệm vụ đã thay đổi. Hãy tải lại.",
  );
  const owner = member && t.owner === user && t.accepted;
  if (a.kind === "remove") {
    check(leader && !t.reports.length, "Không thể xóa nhiệm vụ có báo cáo.");
    p.tasks = p.tasks.filter((item) => item !== t);
    return;
  }
  let action = "";
  switch (a.kind) {
    case "save":
      check(!t.approved, "Đã duyệt hoàn thành.");
      if (t.owner !== a.data.owner) {
        t.accepted = false;
        t.updates = [];
      }
      Object.assign(t, a.data);
      action = "Sửa kế hoạch";
      break;
    case "accept":
      check(
        member && !t.accepted && (!t.owner || t.owner === user),
        "Phân công không còn hiệu lực hoặc đã có người nhận.",
      );
      t.owner = user;
      t.accepted = true;
      action = "Tiếp nhận";
      break;
    case "update":
      check(owner && !t.approved, "Chỉ người đang phụ trách được cập nhật.");
      check(
        a.percent === undefined || (a.percent >= 0 && a.percent <= 100),
        "Tiến độ từ 0 đến 100%.",
      );
      t.updates.push({
        status: a.status,
        percent: a.percent,
        note: a.note,
        id: t.version + 1,
        author: user,
        time: stamp(),
      });
      action =
        a.status +
        " " +
        (a.percent === undefined ? "" : a.percent + "%") +
        " " +
        a.note;
      break;
    case "approve":
      check(
        leader && stage(t) === 2 && t.updates.at(-1)?.id === a.update,
        "Chỉ nhóm trưởng được duyệt bản đã thực hiện mới nhất.",
      );
      t.approved = a.update;
      action = "Duyệt hoàn thành";
      break;
    case "report": {
      const report = a.index === undefined ? null : t.reports[a.index];
      check(
        a.index === undefined
          ? owner
          : report?.author === user && !report.approved,
        "Bạn không có quyền sửa báo cáo này.",
      );
      check(
        a.body.trim() &&
          new RegExp("(?:^|[^a-z0-9-])" + t.id + "(?![a-z0-9-])", "i").test(
            a.commit,
          ),
        "Nội dung commit phải chứa đúng mã " + t.id + ".",
      );
      if (report) Object.assign(report, { body: a.body, commit: a.commit });
      else
        t.reports.push({
          author: user,
          body: a.body,
          commit: a.commit,
          approved: false,
          comments: [],
        });
      action = report ? "Sửa báo cáo" : "Nộp báo cáo";
      break;
    }
    case "comment":
    case "review": {
      const r = t.reports[a.index];
      check(
        r && (leader || (user === "gv" && a.kind === "comment")),
        "Không có quyền duyệt.",
      );
      if (a.kind === "review") {
        check(!r.approved, "Báo cáo đã duyệt.");
        r.approved = true;
        action = "Duyệt báo cáo";
      } else {
        check(a.text.trim(), "Cần nhập nhận xét.");
        r.comments.push(people[user] + " · " + a.text);
        action = "Nhận xét báo cáo";
      }
      break;
    }
  }
  t.version++;
  t.history.push(action + " · " + log);
}
export const criteria = [
  { name: "Mức độ đóng góp", weight: 30 },
  { name: "Chất lượng công việc", weight: 25 },
  { name: "Đúng hạn", weight: 20 },
  { name: "Giao tiếp & hợp tác", weight: 15 },
  { name: "Chủ động", weight: 10 },
];
export const ended = (r: Round) => r.closed || day() > r.end;
export function ballot(r: Round, ids: string[], user: string, b: Ballot) {
  check(
    !ended(r) && !r.confirmed && day() >= r.start,
    "Đợt đánh giá chưa mở hoặc đã đóng.",
  );
  check(
    user === b.from &&
      ids.includes(user) &&
      ids.includes(b.to) &&
      b.to !== user,
    "Chỉ đánh giá thành viên khác cùng nhóm.",
  );
  check(
    b.scores.length === r.criteria.length &&
      r.criteria.every(
        (_, i) =>
          Number.isInteger(b.scores[i]) &&
          b.scores[i] >= 1 &&
          b.scores[i] <= r.max,
      ),
    "Hãy chấm đủ từng tiêu chí theo đúng thang điểm.",
  );
  const i = r.forms.findIndex((x) => x.from === b.from && x.to === b.to);
  if (i < 0) r.forms.push(b);
  else r.forms[i] = b;
}
export function aggregate(r: Round, ids: string[]) {
  check(ended(r), "Chưa kết thúc đợt.");
  return ids.map((student) => {
    const forms = r.forms.filter((b) => b.to === student);
    return {
      student,
      received: forms.length,
      missing: ids.length - 1 - forms.length,
      values: r.criteria.map((_, i) => mean(forms.map((b) => b.scores[i]))),
    };
  });
}
export function confirmRound(rounds: Round[], r: Round) {
  check(
    ended(r) && !rounds.some((x) => x !== r && x.confirmed),
    "Chưa đóng đợt hoặc dự án đã chốt đợt khác.",
  );
  r.confirmed = true;
}
