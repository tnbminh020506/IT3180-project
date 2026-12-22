import test from "node:test";
import assert from "node:assert/strict";
import { seed } from "../src/demo.ts";
import {
  day,
  register,
  takeover,
  recordLeader,
  suggest,
  finalize,
  submitChoice,
  decideTopic,
  used,
  members,
} from "../src/domain.ts";
import {
  editTask,
  ballot,
  confirmRound,
  aggregate,
  rate,
} from "../src/work.ts";
import { conclude, resolveAppeal, appeal } from "../src/scoring.ts";
const pick = (topic) => ({ topic, proposal: "", detail: "" });
const entry = (group) => ({
  group,
  role: "Backend",
  preference: "DT1",
  note: "",
});
test("Đại diện chuyển nhóm giữ nguyên lựa chọn, thành viên còn lại nhận quyền", () => {
  const s = seed("registration");
  register(s, "an", entry("05"), pick("DT1"));
  register(s, "an", entry("02"));
  assert.equal(used(s, "DT1"), 1);
  assert.equal(s.apps["05"].representative, "");
  assert.throws(() => takeover(s, "05", "an"));
  assert.throws(() => decideTopic(s, "05", "DT1"));
  takeover(s, "05", "mai");
  assert.throws(() => takeover(s, "05", "binh"));
  decideTopic(s, "05", "DT1");
  assert.equal(s.apps["05"].representative, "mai");
  assert.equal(s.apps["05"].status, "Đã chốt");
});
test("Đăng ký cá nhân không giữ chỗ, nhóm ghép mới xác nhận sau khi chốt", () => {
  const s = seed("registration");
  for (const id of ["binh", "mai", "huy", "chau"]) register(s, id, entry(""));
  s.plan = suggest(s);
  finalize(s);
  const target = s.entries.binh.group;
  assert.ok(target);
  assert.equal(used(s, "DT1"), 0);
  assert.equal(s.apps[target], undefined);
  submitChoice(s, target, "binh", pick("DT1"));
  assert.equal(s.projects[target], undefined);
  decideTopic(s, target, "DT1");
  assert.equal(s.projects[target].topic, "DT1");
});
test("Một thành viên ghi nhận nhóm trưởng sau khi chốt, độc lập với đại diện", () => {
  const s = seed("registration");
  register(s, "an", entry("05"), pick("DT1"));
  assert.throws(() => recordLeader(s, "05", "an", "binh"));
  s.plan = suggest(s);
  finalize(s);
  for (const id of ["gv", "ql", "long"])
    assert.throws(() => recordLeader(s, "05", id, "binh"));
  assert.throws(() => recordLeader(s, "05", "an", "long"));
  recordLeader(s, "05", "mai", "binh");
  assert.equal(s.leaders["05"], "binh");
  assert.equal(s.apps["05"].representative, "an");
  assert.throws(() => recordLeader(s, "05", "an", "an"));
});
test("Giao việc, đổi người nhận, phản hồi, duyệt tiến độ và khóa dự án", () => {
  const s = seed("active"),
    p = s.projects["05"];
  const data = {
    title: "Lịch tuần",
    due: day(1),
    week: 2,
    position: "Backend",
    owner: "an",
    details: "Mô tả",
  };
  const add = { kind: "save", data };
  assert.throws(() => editTask(s, "05", "an", undefined, add));
  editTask(s, "05", "binh", undefined, add);
  const t = p.tasks.at(-1),
    act = (user, a) => editTask(s, "05", user, t, a);
  const update = { kind: "update", status: "Đã thực hiện", note: "Đã xong" };
  assert.throws(() => act("an", update));
  act("an", { kind: "accept" });
  act("binh", { kind: "save", data: { ...data, owner: "binh" } });
  assert.throws(() => act("an", update));
  act("binh", { kind: "accept" });
  act("binh", { kind: "report", body: "Kết quả", commit: t.id + " · báo cáo" });
  act("gv", { kind: "comment", index: 0, text: "Đã xem" });
  assert.match(t.reports[0].comments[0], /Đã xem/);
  assert.throws(() => act("gv", { kind: "review", index: 0, text: "" }));
  act("binh", update);
  act("binh", { kind: "approve", update: t.updates.at(-1).id });
  assert.equal(rate(p.tasks), 33);
  const r = p.rounds[0];
  r.closed = true;
  confirmRound(p.rounds, r);
  const ids = members(s, "05");
  conclude(s, "05", Object.fromEntries(ids.map((i) => [i, 8])));
  assert.throws(() => act("binh", update));
  assert.throws(() => editTask(s, "05", "binh", undefined, add));
});
test("Thiếu toàn bộ lượt nhận không bị gán 0 và phải dừng tổng kết", () => {
  const s = seed("results"),
    p = s.projects["02"],
    r = p.rounds[0],
    ids = members(s, "02");
  r.forms = r.forms.filter((b) => b.to !== ids[0]);
  const result = aggregate(r, ids)[0];
  assert.equal(result.missing, ids.length - 1);
  assert.deepEqual(result.values, [null, null, null, null, null]);
  assert.throws(() =>
    conclude(s, "02", Object.fromEntries(ids.map((i) => [i, 8]))),
  );
  assert.equal(p.summary, undefined);
});
test("Không sửa phiếu ngoài hạn và không thay đổi kết luận phúc khảo đã lưu", () => {
  const s = seed("active"),
    r = s.projects["05"].rounds[0];
  r.end = day(-1);
  assert.throws(() => ballot(r, members(s, "05"), "an", r.forms[0]));
  const b = seed("results").projects["05"].summary;
  appeal(b, "an", "Kiểm tra");
  assert.throws(() => resolveAppeal(b, 0, "Chỉnh", 11));
  assert.equal(b.appeals[0].conclusion, "");
  resolveAppeal(b, 0, "Chỉnh", 0);
  assert.equal(b.scores.find((x) => x.student === "an").grade, 0);
  assert.throws(() => resolveAppeal(b, 0, "Chỉnh lại", 9));
});
