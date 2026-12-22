export type Scenario = "active" | "registration" | "results";
export const scenarios = {
  active: "Thực hiện dự án",
  registration: "Đăng ký nhóm và đề tài",
  results: "Tổng kết và phúc khảo",
};
export const roles = [
  "Backend",
  "Frontend",
  "Fullstack",
  "Tester / QA",
  "BA / Thiết kế",
  "DevOps",
];
export const people: Record<string, string> = {
  an: "Nguyễn Văn An",
  binh: "Trần Thị Bình",
  gv: "TS. Lê Minh Cường",
  ql: "ThS. Phạm Thu Hà",
  mai: "Lê Thị Mai",
  huy: "Phạm Quốc Huy",
  chau: "Đỗ Minh Châu",
  long: "Vũ Hoàng Long",
  trang: "Hoàng Thu Trang",
  tu: "Trịnh Tú",
  khanh: "Ngô Khánh",
  thao: "Bùi Thảo",
};
export const studentIds = Object.keys(people).filter(
  (id) => !["gv", "ql"].includes(id),
);
export const mssv = (id: string) =>
  "20215" +
  ["001", "012", "123", "087", "190", "044", "211", "266", "301", "236"][
    studentIds.indexOf(id)
  ];
export const email = (id: string) =>
  id === "an"
    ? "an.nv215001@sis.hust.edu.vn"
    : id +
      (studentIds.includes(id)
        ? mssv(id).slice(2) + "@sis.hust.edu.vn"
        : "@hust.edu.vn");
export const teamName = (id: string) => (id ? "Nhóm " + id : "Danh sách chờ");
export function day(offset = 0, date = new Date()) {
  const d = new Date(date);
  d.setDate(d.getDate() + offset);
  return [
    d.getFullYear(),
    String(d.getMonth() + 1).padStart(2, "0"),
    String(d.getDate()).padStart(2, "0"),
  ].join("-");
}
export const stamp = () => new Date().toLocaleString("vi-VN");
export const fmt = (iso: string) => iso.split("-").reverse().join("/");
export function check(condition: unknown, message: string): asserts condition {
  if (!condition) throw new Error(message);
}
export const mean = (values: number[]) =>
  values.length ? values.reduce((a, b) => a + b, 0) / values.length : null;
export type Evidence = {
  file?: File;
  sample?: string;
  link: string;
  note: string;
  verified: boolean;
};
export type Profile = {
  skills: string[];
  experience: string;
  contact: string;
  phone: string;
  evidence: Evidence[];
  cpa: number | null;
  updated: string;
};
export type Topic = {
  title: string;
  field: string;
  capacity: number;
  requirements: string;
};
export type Entry = {
  group: string;
  role: string;
  preference: string;
  note: string;
};
export type Choice = { topic: string; proposal: string; detail: string };
export type Application = {
  representative: string;
  choice: Choice;
  feedback: string;
  status: "Chờ xử lý" | "Cần sửa" | "Đã chốt";
};
export type TaskStatus = "Cần làm" | "Đang làm" | "Đã thực hiện";
export type TaskReport = {
  author: string;
  commit: string;
  body: string;
  approved: boolean;
  comments: string[];
};
export type Task = {
  id: string;
  title: string;
  week: number;
  position: string;
  due: string;
  owner: string;
  accepted: boolean;
  details: string;
  version: number;
  updates: {
    status: TaskStatus;
    note: string;
    percent?: number;
    id: number;
    author: string;
    time: string;
  }[];
  approved?: number;
  history: string[];
  reports: TaskReport[];
};
export type Criterion = { name: string; weight: number };
export type Ballot = {
  from: string;
  to: string;
  scores: number[];
  comment: string;
};
export type Round = {
  title: string;
  start: string;
  end: string;
  max: number;
  criteria: Criterion[];
  forms: Ballot[];
  closed: boolean;
  confirmed: boolean;
};
export type Score = {
  student: string;
  progress: number;
  teamwork: number;
  peer: number;
  grade: number;
  sourceId: string;
  missing: number;
};
export type Summary = {
  at: string;
  snapshot: { tasks: Task[]; round: Round };
  scores: Score[];
  published: string;
  changes: {
    student: string;
    before: number;
    after: number;
    reason: string;
    time: string;
  }[];
  appeals: {
    student: string;
    message: string;
    conclusion: string;
    time: string;
  }[];
};
export type Project = {
  id: string;
  topic: string;
  end: string;
  tasks: Task[];
  next: number;
  comments: string[];
  rounds: Round[];
  summary?: Summary;
};
export type State = {
  version: number;
  profiles: Record<string, Profile>;
  entries: Record<string, Entry>;
  apps: Record<string, Application>;
  topics: Record<string, Topic>;
  start: string;
  end: string;
  courseEnd: string;
  criteria: { min: number; max: number; required: string[] };
  plan?: Record<string, string>;
  locked: boolean;
  leaders: Record<string, string>;
  projects: Record<string, Project>;
};
export type Act = (draft: State) => void;
export const members = (s: State, g: string) =>
  Object.keys(s.entries).filter((id) => g && s.entries[id].group === g);
export const groups = (s: State) => [
  ...new Set(
    Object.values(s.entries)
      .map((e) => e.group)
      .filter(Boolean),
  ),
];
export const groupOf = (s: State, user: string) => s.entries[user]?.group || "";
export const isLeader = (s: State, user: string) =>
  s.locked && s.leaders[groupOf(s, user)] === user;
export const complete = (p?: Profile) =>
  !!p?.skills.length && !!p.experience.trim();
export const used = (s: State, topic: string, except = "") =>
  Object.entries(s.apps).filter(
    ([g, a]) =>
      g !== except && a.choice.topic === topic && a.status !== "Cần sửa",
  ).length;
export const open = (s: State) => s.start <= day() && s.end >= day();
export const project = (topic: string, g: string, end: string): Project => ({
  id: "DA-" + g,
  topic,
  end,
  tasks: [],
  next: 1,
  comments: [],
  rounds: [],
});
function connect(s: State, g: string) {
  const app = s.apps[g];
  if (s.locked && members(s, g).length && app?.status === "Đã chốt") {
    const p = (s.projects[g] ??= project(app.choice.topic, g, s.courseEnd));
    p.topic = app.choice.topic;
  }
}
function hasSpace(s: State, g: string, id: string) {
  return s.topics[id] && used(s, id, g) < s.topics[id].capacity;
}
export function submitChoice(
  s: State,
  g: string,
  user: string,
  choice: Choice,
) {
  const app = s.apps[g];
  check(members(s, g).includes(user), "Bạn không thuộc đơn nhóm này.");
  check(
    app?.status !== "Đã chốt" && (!app || app.representative === user),
    "Chỉ đại diện được sửa trước khi chốt.",
  );
  check(open(s), "Đã hết hạn đăng ký đề tài.");
  check(
    Boolean(choice.topic) !== Boolean(choice.proposal.trim()),
    "Chọn đúng một đề tài hoặc đề xuất.",
  );
  if (choice.topic)
    check(
      hasSpace(s, g, choice.topic),
      "Đề tài đã đầy. Đơn nhóm vẫn được giữ, hãy chọn lại.",
    );
  else check(choice.detail.trim(), "Cần mô tả đề xuất.");
  s.apps[g] = {
    choice,
    representative: user,
    status: "Chờ xử lý",
    feedback: "",
  };
  connect(s, g);
}
export function register(
  s: State,
  user: string,
  entry: Entry,
  choice?: Choice,
) {
  check(!s.locked && open(s), "Đợt đăng ký đã đóng.");
  check(
    complete(s.profiles[user]),
    "Vui lòng bổ sung kỹ năng và kinh nghiệm. Minh chứng là tùy chọn.",
  );
  check(
    roles.includes(entry.role) &&
      (!!s.topics[entry.preference] || !!entry.group),
    "Kiểm tra vai trò và đề tài mong muốn.",
  );
  const prev = groupOf(s, user);
  if (prev !== entry.group) {
    check(
      !entry.group || members(s, entry.group).length < s.criteria.max,
      "Nhóm đã đủ người.",
    );
    check(
      s.apps[prev]?.status !== "Đã chốt",
      "Đề tài đã chốt. Không thể chuyển nhóm.",
    );
    if (s.apps[prev]) {
      if (members(s, prev).length === 1) delete s.apps[prev];
      else if (s.apps[prev].representative === user)
        s.apps[prev].representative = "";
    }
  }
  s.entries[user] = entry;
  delete s.plan;
  // A failed topic request must not roll back a valid team application.
  if (choice && entry.group && !s.apps[entry.group]) {
    try {
      submitChoice(s, entry.group, user, choice);
    } catch (e) {
      return (e as Error).message;
    }
  }
  return "";
}
export function takeover(s: State, g: string, user: string) {
  const app = s.apps[g];
  check(
    app &&
      !app.representative &&
      app.status !== "Đã chốt" &&
      members(s, g).includes(user),
    "Chỉ thành viên của đơn đang thiếu đại diện được xác nhận.",
  );
  app.representative = user;
}
export function recordLeader(s: State, g: string, user: string, id: string) {
  check(
    s.locked &&
      !s.leaders[g] &&
      [user, id].every((i) => members(s, g).includes(i)),
    "Chỉ thành viên được ghi nhận nhóm trưởng sau khi chốt nhóm.",
  );
  s.leaders[g] = id;
}
export function decideTopic(
  s: State,
  g: string,
  id: string,
  feedback = "",
  requirements?: string,
) {
  const app = s.apps[g];
  check(app, "Không tìm thấy đơn.");
  check(
    app.representative && members(s, g).includes(app.representative),
    "Cần xác nhận đại diện mới trước khi xử lý.",
  );
  if (!id) {
    check(
      feedback.trim() && app.status !== "Đã chốt",
      "Cần có góp ý trước khi trả đơn.",
    );
    app.feedback = feedback;
    app.status = "Cần sửa";
    return;
  }
  check(hasSpace(s, g, id), "Đề tài đã đầy. Vui lòng chọn lại.");
  check(!s.projects[g]?.summary, "Dự án đã kết thúc.");
  if (requirements !== undefined) s.topics[id].requirements = requirements;
  app.status = "Đã chốt";
  app.choice.topic = id;
  app.feedback = feedback;
  connect(s, g);
}
export function suggest(s: State) {
  const plan: Record<string, string> = {};
  const { min, max, required } = s.criteria;
  const ids = Object.keys(s.entries);
  const assigned = (g: string) => ids.filter((id) => plan[id] === g);
  const free = ids.filter((id) => !s.entries[id].group);
  ids.forEach((id) => (plan[id] = groupOf(s, id)));
  function fill(g: string, topic: string) {
    const pool = free.filter(
      (i) => !plan[i] && s.entries[i].preference === topic,
    );
    while (pool.length && assigned(g).length < max) {
      const missing = required.filter(
        (r) => !assigned(g).some((i) => s.entries[i].role === r),
      );
      const weight = (i: string) =>
        Number(missing.includes(s.entries[i].role)) * 10 +
        (s.profiles[i].cpa ?? 0) +
        Number(s.profiles[i].evidence.some((e) => e.verified));
      pool.sort((a, b) => weight(b) - weight(a));
      plan[pool.shift()!] = g;
    }
  }
  for (const g of groups(s))
    fill(g, s.apps[g]?.choice.topic || s.entries[members(s, g)[0]].preference);
  let n = 1;
  for (const topic of Object.keys(s.topics)) {
    const remaining = () =>
      free.filter((i) => !plan[i] && s.entries[i].preference === topic);
    while (remaining().length >= min) {
      while (Object.values(plan).includes(String(n).padStart(2, "0"))) n++;
      fill(String(n++).padStart(2, "0"), topic);
    }
  }
  return plan;
}
export function finalize(s: State) {
  const plan = s.plan;
  check(
    !s.locked &&
      plan &&
      Object.keys(plan).length === Object.keys(s.entries).length,
    "Hãy tạo lại phương án.",
  );
  const { min, max, required } = s.criteria;
  for (const [id, e] of Object.entries(s.entries)) {
    check(
      Object.hasOwn(plan, id) && (!e.group || e.group === plan[id]),
      "Phải giữ thành viên hiện có và bao phủ mọi đăng ký.",
    );
  }
  for (const g of new Set(Object.values(plan).filter(Boolean))) {
    const ids = Object.keys(plan).filter((i) => plan[i] === g);
    check(
      ids.length >= min &&
        ids.length <= max &&
        required.every((r) => ids.some((i) => s.entries[i].role === r)),
      teamName(g) + " chưa đạt tiêu chí. Hãy xếp lại hoặc sửa tiêu chí.",
    );
  }
  for (const [id, g] of Object.entries(plan)) s.entries[id].group = g;
  s.locked = true;
  s.leaders = {};
  for (const g of groups(s)) connect(s, g);
}
