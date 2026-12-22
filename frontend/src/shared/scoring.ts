import {
  check,
  members,
  stamp,
  day,
  type State,
  type Summary,
  type Score,
} from "./domain.ts";
import { aggregate } from "./work.ts";
export const round1 = (x: number) => Math.round((x + Number.EPSILON) * 10) / 10;
function valid(x: number) {
  return Number.isFinite(x) && x >= 0 && x <= 10;
}
export function conclude(
  s: State,
  g: string,
  teamwork: Record<string, number>,
) {
  const p = s.projects[g],
    ids = members(s, g);
  check(!p.summary, "Đã kết thúc dự án.");
  const finals = p.rounds.filter((r) => r.confirmed);
  check(finals.length === 1, "Cần đúng một đợt đánh giá chéo đã xác nhận.");
  const round = finals[0],
    rows = aggregate(round, ids);
  const scores = rows.map(({ student, values, missing }): Score => {
    const tasks = p.tasks.filter((t) => t.owner === student);
    check(
      tasks.length &&
        values.every((v) => v !== null) &&
        valid(teamwork[student]),
      "Thiếu nhiệm vụ, điểm làm việc nhóm hoặc kết quả đánh giá chéo. Chưa thể tổng kết.",
    );
    const progress =
      (10 * tasks.filter((t) => t.approved !== undefined).length) /
      tasks.length;
    const peer =
      values.reduce<number>(
        (sum, v, i) => sum + v! * round.criteria[i].weight,
        0,
      ) /
      (round.max * 10);
    const grade = round1(progress * 0.4 + teamwork[student] * 0.3 + peer * 0.3);
    return {
      student,
      progress,
      teamwork: teamwork[student],
      peer,
      grade,
      missing,
      sourceId: [p.id, p.rounds.indexOf(round) + 1, student].join("/"),
    };
  });
  p.summary = {
    at: stamp(),
    snapshot: structuredClone({ tasks: p.tasks, round }),
    scores,
    published: "",
    appeals: [],
    changes: [],
  };
}
export function adjust(
  summary: Summary,
  student: string,
  value: number,
  reason: string,
) {
  const score = summary.scores.find((x) => x.student === student);
  check(score && valid(value) && reason.trim(), "Cần nhập điểm 0–10 và lý do.");
  if (score.grade !== value) {
    summary.changes.push({
      student,
      before: score.grade,
      after: value,
      reason,
      time: stamp(),
    });
    score.grade = value;
  }
}
export function appeal(summary: Summary, user: string, message: string) {
  check(
    summary.published >= day() &&
      summary.scores.some((r) => r.student === user) &&
      message.trim(),
    "Chưa công bố, đã hết hạn hoặc thiếu nội dung.",
  );
  summary.appeals.push({
    student: user,
    message,
    time: stamp(),
    conclusion: "",
  });
}
export function resolveAppeal(
  summary: Summary,
  index: number,
  conclusion: string,
  value?: number,
) {
  const item = summary.appeals[index];
  check(
    item && !item.conclusion && conclusion.trim(),
    "Cần kết luận cho yêu cầu chưa xử lý.",
  );
  if (value !== undefined) adjust(summary, item.student, value, conclusion);
  item.conclusion = conclusion;
}
