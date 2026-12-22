import test from "node:test";
import assert from "node:assert/strict";
import { seed } from "../src/demo.ts";
import {
  day,
  complete,
  register,
  suggest,
  finalize,
  submitChoice,
  decideTopic,
  used,
  members,
} from "../src/domain.ts";
import {
  aggregate,
  confirmRound,
  ballot,
  editTask,
  stage,
  late,
  rate,
} from "../src/work.ts";
import { conclude, adjust, appeal, resolveAppeal } from "../src/scoring.ts";
const choice = (topic = "DT1") => ({ topic, proposal: "", detail: "" });
const entry = (group = "05") => ({
  group,
  role: "Backend",
  preference: "DT1",
  note: "",
});
test("UC01–02: không bắt buộc minh chứng, giữ đơn khi đề tài hết chỗ", () => {
  const s = seed("registration");
  assert.equal(s.profiles.an.evidence.length, 0);
  assert.ok(complete(s.profiles.an));
  assert.match(register(s, "an", entry(), choice("DT3")), /đầy/);
  assert.equal(s.entries.an.group, "05");
  assert.equal(s.apps["05"], undefined);
  submitChoice(s, "05", "an", choice());
  assert.equal(s.apps["05"].representative, "an");
  assert.throws(() => submitChoice(s, "05", "binh", choice("DT2")));
  assert.throws(() => register(s, "thao", entry()));
});
test("UC02: đổi nhóm trong hạn, mỗi sinh viên chỉ có một đăng ký", () => {
  const s = seed("registration");
  register(s, "an", entry());
  register(s, "an", entry("02"));
  assert.ok(!members(s, "05").includes("an"));
  assert.equal(members(s, "02").filter((x) => x === "an").length, 1);
  s.end = day(-1);
  assert.throws(() => register(s, "an", entry()));
});
test("UC02: không tự nới điều kiện và không bỏ sót đăng ký", () => {
  const s = seed("registration");
  s.plan = suggest(s);
  const id = s.plan.huy;
  delete s.plan.huy;
  assert.throws(() => finalize(s));
  s.plan.huy = id;
  s.criteria.required = ["DevOps"];
  assert.throws(() => finalize(s));
  assert.ok(!s.locked);
});
for (const first of ["team", "topic"])
  test("UC02–03: tạo đúng một dự án khi chốt sau cùng, thứ tự " + first, () => {
    const s = seed("registration");
    register(s, "an", entry(), choice());
    s.plan = suggest(s);
    const lock = () => finalize(s),
      approve = () => decideTopic(s, "05", "DT1");
    const actions = first === "team" ? [lock, approve] : [approve, lock];
    actions[0]();
    assert.equal(s.projects["05"], undefined);
    actions[1]();
    assert.equal(s.projects["05"].topic, "DT1");
    assert.equal(s.leaders["05"], undefined);
    assert.throws(() => submitChoice(s, "05", "an", choice("DT2")));
    const p = s.projects["05"];
    assert.throws(() => decideTopic(s, "05", "DT3"));
    assert.equal(used(s, "DT1"), 1);
    decideTopic(s, "05", "DT2");
    assert.equal(used(s, "DT1"), 0);
    assert.equal(s.projects["05"], p);
    assert.equal(p.topic, "DT2");
  });
test("UC03: sửa đề xuất trên cùng đơn hoặc chọn lại từ kho", () => {
  const s = seed("registration");
  submitChoice(s, "05", "mai", {
    topic: "",
    proposal: "Bản thử",
    detail: "Phạm vi ban đầu",
  });
  decideTopic(s, "05", "", "Cần sửa");
  assert.equal(s.apps["05"].status, "Cần sửa");
  submitChoice(s, "05", "mai", choice());
  assert.equal(used(s, "DT1"), 1);
  assert.equal(s.apps["05"].representative, "mai");
});
test("UC04: thành viên tự nhận duy nhất, đúng nhóm và phân công", () => {
  const s = seed("active"),
    p = s.projects["05"],
    t = p.tasks[1],
    ref = structuredClone(t);
  assert.throws(() => editTask(s, "05", "long", ref, { kind: "accept" }));
  editTask(s, "05", "an", ref, { kind: "accept" });
  assert.throws(() => editTask(s, "05", "mai", ref, { kind: "accept" }));
  assert.throws(() => editTask(s, "05", "mai", t, { kind: "accept" }));
  assert.equal(t.owner, "an");
  assert.ok(t.accepted);
  assert.throws(() =>
    editTask(s, "05", "binh", t, {
      kind: "save",
      data: { ...t, due: day(30) },
    }),
  );
});
test("UC04: mã commit chính xác, đúng tác giả, chặn xóa và khóa sau duyệt báo cáo", () => {
  const s = seed("active"),
    t = s.projects["05"].tasks[2];
  const report = { kind: "report", body: "Kiểm thử", commit: "[TM-24] test" };
  const act = (id, a) => editTask(s, "05", id, t, a);
  for (const commit of ["", "TM-240", "ATM-24", "TM-2"])
    assert.throws(() => act("an", { ...report, commit }));
  act("an", report);
  assert.throws(() => act("binh", { kind: "remove" }));
  assert.throws(() => act("mai", { ...report, index: 0 }));
  act("an", { ...report, index: 0 });
  act("binh", { kind: "review", index: 0 });
  assert.throws(() => act("an", { ...report, index: 0 }));
  assert.equal(stage(t), 1);
});
test("UC05: duyệt đúng bản mới nhất, không tự hoàn thành việc quá hạn", () => {
  const s = seed("active"),
    p = s.projects["05"],
    t = p.tasks[3];
  const update = () =>
    editTask(s, "05", "mai", t, {
      kind: "update",
      status: "Đã thực hiện",
      note: "",
    });
  const approve = (id, ref, n) =>
    editTask(s, "05", id, ref, { kind: "approve", update: n });
  update();
  const old = structuredClone(t);
  update();
  assert.ok(late(t));
  assert.throws(() => approve("binh", old, old.updates.at(-1).id));
  assert.throws(() => approve("binh", t, old.updates.at(-1).id));
  assert.throws(() => approve("gv", t, t.updates.at(-1).id));
  assert.equal(rate(p.tasks), 25);
  approve("binh", t, t.updates.at(-1).id);
  assert.equal(stage(t), 3);
  assert.equal(late(t), false);
});
test("UC06: mỗi cặp có hướng chỉ một phiếu, không tự chấm hoặc chấm ngoài nhóm", () => {
  const s = seed("active"),
    r = s.projects["05"].rounds[0],
    ids = members(s, "05");
  const send = (to, scores = [5, 4, 3, 2, 1]) =>
    ballot(r, ids, "an", { from: "an", to, scores, comment: "" });
  for (const to of ["an", "long"]) assert.throws(() => send(to));
  assert.throws(() => send("mai", [3]));
  assert.throws(() => send("mai", [3, 4, 5, 6, 7]));
  send("mai");
  const n = r.forms.length;
  send("mai", [5, 5, 5, 5, 5]);
  assert.equal(n, r.forms.length);
  r.closed = true;
  assert.throws(() => send("mai"));
  const rows = aggregate(r, ids);
  assert.equal(
    rows.reduce((n, row) => n + row.missing, 0),
    ids.length * (ids.length - 1) - n,
  );
  assert.equal(rows.find((x) => x.student === "huy").values[0], 5);
  confirmRound([r], r);
  const other = { ...r, confirmed: false };
  assert.throws(() => confirmRound([r, other], other));
});
test("UC07: thiếu nguồn thì dừng, chốt một đợt và giữ bản nguồn độc lập", () => {
  const s = seed("results"),
    p = s.projects["02"],
    scores = Object.fromEntries(members(s, "02").map((i) => [i, 8]));
  assert.throws(() => conclude(s, "02", {}));
  p.rounds[0].confirmed = false;
  assert.throws(() => conclude(s, "02", scores));
  p.rounds[0].confirmed = true;
  conclude(s, "02", scores);
  const b = p.summary;
  assert.equal(b.scores[0].grade, 9.1);
  assert.equal(b.scores[2].missing, 1);
  p.tasks[0].title = "Đã thay đổi";
  assert.notEqual(p.tasks[0].title, b.snapshot.tasks[0].title);
  assert.throws(() => appeal(b, "long", "Chưa công bố"));
});
test("UC07: phúc khảo giữ nguyên có kết luận, đổi điểm có lịch sử, kiểm tra hạn", () => {
  const b = seed("results").projects["05"].summary;
  appeal(b, "an", "Kiểm tra");
  assert.throws(() => resolveAppeal(b, 0, ""));
  resolveAppeal(b, 0, "Giữ nguyên");
  assert.equal(b.changes.length, 0);
  appeal(b, "an", "Kiểm tra lại");
  resolveAppeal(b, 1, "Đã đối chiếu", 9.5);
  assert.equal(b.changes[0].before, 9.1);
  assert.equal(b.changes[0].after, 9.5);
  assert.throws(() => adjust(b, "an", 8, ""));
  b.published = day(-1);
  assert.throws(() => appeal(b, "an", "Quá hạn"));
});
