// Run explicitly against the isolated local-ui fixture. The --check option reads existing rounds only.
import assert from "node:assert/strict";
import { loadWorkspace } from "../src/live/workspace.ts";
import { client } from "../src/live/api.ts";
const root = "http://127.0.0.1:4183/api";
const guest = client("", root).api;
const login = async (id) =>
  client((await guest("/local/session/" + id, "POST")).token, root).api;
const [manager, teacher, a, b, c, d] = await Promise.all(
  ["ql", "gv", "an", "binh", "mai", "huy"].map(login),
);
const blocked = (promise, status = 403) =>
  assert.rejects(promise, (e) => e.status === status);
await blocked(guest("/me"), 401);
if (process.argv.includes("--check")) {
  const [staff, student, instructor] = await Promise.all(
    [manager, a, teacher].map((api) => loadWorkspace(api, {})),
  );
  assert.ok(staff.manager && !staff.project);
  assert.ok(instructor.teacher);
  assert.equal(student.me.student_id, "an");
  assert.ok(Array.isArray((await a("/profile")).profile.skills));
  assert.ok(student.rounds.length);
  for (const round of student.rounds) {
    const w = await loadWorkspace(a, { round: round.id });
    if (!w.project) continue;
    const t = await loadWorkspace(teacher, {
      round: round.id,
      project: w.project.project_id,
    });
    assert.deepEqual(w.board.tasks, t.board.tasks);
    const report = w.board.reports[0];
    if (report) {
      const path = "/final-reports/" + report.id;
      const mine = await a(path + "/mine");
      assert.equal(mine.grade.memberId, w.mine.member_id);
      assert.ok(
        mine.components.every(
          (c) => !c.individualGradeId || c.individualGradeId === mine.grade.id,
        ),
      );
      assert.ok(
        (await teacher(path)).grades.some(
          (g) =>
            g.id === mine.grade.id && g.totalScore === mine.grade.totalScore,
        ),
      );
      await blocked(a(path));
    }
    const reviews = await a(w.projectPath + "/reviews");
    for (const r of reviews) {
      const form = await a("/reviews/" + r.id + "/form");
      assert.ok(form.submitted.every((f) => f.senderId === w.mine.member_id));
      await blocked(a("/reviews/" + r.id));
    }
  }
  console.log(
    "Workspace data and role checks passed for",
    student.rounds.length,
    "rounds",
  );
  process.exit(0);
}
await manager("/courses/IT3180/profiles", "POST");
for (const api of [a, b, c, d]) {
  const profile = await api("/profile");
  if (!profile.profile.skills.length)
    await api("/profile", "PUT", {
      skills: ["Java", "React"],
      experience: "Dự án học phần",
    });
}
const time = (days) => new Date(Date.now() + days * 86400000).toISOString();
const window = {
  from: time(-1 / 1440),
  until: time(14),
  size: 2,
  allowProposals: true,
};
const r =
  "/rounds/" + (await manager("/courses/IT3180/rounds", "POST", window)).id;
const tr = await teacher(r + "/topic-rounds", "POST", window);
const topic = await teacher("/topic-rounds/" + tr.id + "/topics", "POST", {
  name: "Hệ thống quản lý dự án TeamMatch",
  requirements: "React, Spring Boot và PostgreSQL",
  limit: 3,
});
const topicId = topic.id;
const demo = process.argv.includes("--demo");
if (!demo) {
  const app = (
    await c(r + "/applications", "POST", {
      roles: { mai: "BA", huy: "QA" },
      choice: { proposal: "Quản lý lịch học" },
    })
  ).application.id;
  const next = (
    await a(r + "/applications", "POST", {
      roles: { an: "Backend" },
      choice: { topicId },
    })
  ).application.id;
  await c(r + "/application/" + next, "PUT");
  const proposal = (await teacher(r + "/directory")).applications.find(
    (x) => x.id === app,
  );
  assert.equal(proposal.sender_id, null);
  await teacher(
    "/proposals/" + proposal.proposal_id + "/feedback?decision=APPROVED",
    "POST",
    "Đồng ý",
  );
  await blocked(teacher("/applications/" + app + "/finalize", "POST"), 409);
  await blocked(c("/applications/" + app + "/representative", "POST"));
  await d("/applications/" + app + "/representative", "POST");
  await teacher("/applications/" + app + "/finalize", "POST");
  await b(r + "/registration", "POST", { role: "Frontend", topicId });
  await b(r + "/application/" + app, "PUT");
} else {
  await a(r + "/registration", "POST", { role: "Backend", topicId });
  await b(r + "/registration", "POST", { role: "Frontend", topicId });
}
const plan = await manager(r + "/plans", "POST");
const view = await manager("/plans/" + plan.id);
const names = Object.fromEntries(
  view.allocations.map((x) => [
    x.registrationId,
    ["an", demo ? "binh" : "mai"].includes(
      view.registrations.find((y) => y.id === x.registrationId).studentId,
    )
      ? "Nhóm 01"
      : "Nhóm 02",
  ]),
);
await manager("/plans/" + plan.id + "?version=0", "PATCH", names);
const teams = await manager(
  "/plans/" + plan.id + "/finalize?version=1",
  "POST",
  {},
);
const team = teams.find((x) => x.name === "Nhóm 01");
const peer = demo ? b : c;
const outside = demo ? c : b;
await blocked(outside("/teams/" + team.id + "/leader?student=an", "POST"));
await peer("/teams/" + team.id + "/leader?student=an", "POST");
await blocked(a("/teams/" + team.id + "/leader?student=an", "POST"), 409);
if (demo)
  await b("/applications/" + team.applicationId + "/choice", "POST", {
    topicId,
  });
const project = await teacher(
  "/applications/" + team.applicationId + "/finalize",
  "POST",
);
const p = "/projects/" + project.id;
await blocked(outside(p + "/board"));
const members = await a(p + "/members");
const me = members.find((x) => x.studentId === "an").id;
const other = members.find((x) => x.id !== me).id;
let i = 0;
for (const who of [a, peer]) {
  const title = ["Thiết kế cơ sở dữ liệu", "Xây dựng màn hình đăng ký nhóm"][
    i++
  ];
  const task = await a(p + "/tasks", "POST", {
    title,
    week: 1,
    position: who === a ? "Backend" : "Frontend",
    deadline: time(7),
  });
  const path = "/tasks/" + task.id;
  await who(path + "/claim?version=0", "POST");
  await blocked(who(path + "/claim?version=0", "POST"), 409);
  await who(path + "/reports", "POST", {
    content: "Đã hoàn thành bản đầu",
    hash: "abcdef1",
    message: "fix " + task.id,
  });
  const update = await who(path + "/updates?version=1", "POST", {
    status: "DONE",
    percentage: 100,
    note: "Đã kiểm thử",
  });
  if (!demo || who === a)
    await a(path + "/approve?version=2&updateId=" + update.update.id, "POST");
}
assert.equal((await peer(p + "/board")).tasks.length, 2);
const review = await teacher(p + "/reviews", "POST", {
  ...window,
  criteria: [
    { name: "Chất lượng", maxScore: 5, weight: 3, required: true },
    { name: "Phối hợp", maxScore: 5, weight: 1, required: true },
  ],
});
const link = "/reviews/" + review.id;
if (demo) {
  for (const [title, position] of [
    ["Hoàn thiện API hồ sơ", "Backend"],
    ["Kiểm thử luồng phúc khảo", "Tester / QA"],
  ]) {
    const t = await a(p + "/tasks", "POST", {
      title,
      position,
      week: 2,
      deadline: time(10),
    });
    if (position === "Backend") {
      await a("/tasks/" + t.id + "/claim?version=0", "POST");
      await a("/tasks/" + t.id + "/updates?version=1", "POST", {
        status: "IN_PROGRESS",
        percentage: 60,
        note: "Đang tích hợp API",
      });
    }
  }
  console.log("Demo ready");
} else {
  for (const who of [a, peer]) {
    const { criteria } = await who(link + "/form");
    await who(link + "/form", "POST", [
      {
        recipient: who === a ? other : me,
        scores: Object.fromEntries(
          criteria.map((x) => [x.id, x.weight === 3 ? 5 : 3]),
        ),
        comment: "Tốt",
      },
    ]);
  }
  await teacher(link + "/close", "POST");
  const results = await teacher(link + "/aggregate", "POST");
  assert.equal(results[0].aggregateScore, 9);
  await teacher(link + "/confirm", "POST");
  await blocked(teacher(p + "/finish", "POST", { [me]: 8 }), 409);
  const report = await teacher(p + "/finish", "POST", { [me]: 8, [other]: 9 });
  const f = "/final-reports/" + report.id;
  await blocked(a(f + "/mine"));
  await blocked(
    teacher(
      f + "/publish?version=0&until=" + encodeURIComponent(time(-1)),
      "POST",
    ),
    409,
  );
  await teacher(
    f + "/publish?version=0&until=" + encodeURIComponent(time(7)),
    "POST",
  );
  const mine = await a(f + "/mine");
  assert.equal(mine.grade.totalScore, 9.1);
  const appeal = await a(f + "/appeals", "POST", "Xem lại điểm làm việc nhóm");
  const details = await teacher(f);
  const change = {
    component: details.parts.find(
      (x) => x.individualGradeId === mine.grade.id && x.type === "TEAMWORK",
    ).id,
    score: 9,
    reason: "Đã đối chiếu",
    version: details.report.version,
  };
  await teacher("/appeals/" + appeal.id + "/resolve", "POST", {
    result: "Cập nhật",
    change,
  });
  assert.equal((await a(f + "/mine")).grade.totalScore, 9.4);
  assert.equal((await peer(f + "/mine")).appeals.length, 0);
  console.log("UC01–07 live API passed");
}
