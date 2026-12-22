import {
  type State,
  type Scenario,
  type Profile,
  studentIds,
  day,
  project,
  roles,
  stamp,
  members,
} from "./domain.ts";
import { conclude } from "./scoring.ts";
import { criteria } from "./work.ts";
export function profile(id: string): Profile {
  return {
    skills:
      id === "an" ? ["React", "Node.js", "PostgreSQL", "Git"] : ["Java", "Git"],
    experience: "Tham gia CLB Lập trình SoICT.",
    contact: "",
    phone: "",
    updated: stamp(),
    cpa: id === "an" ? 3.29 : 3 + (studentIds.indexOf(id) % 5) / 5,
    evidence: ["huy", "chau"].includes(id)
      ? [
          {
            sample: "Chứng chỉ kỹ năng lập trình",
            link: "",
            note: "Dữ liệu mẫu",
            verified: true,
          },
        ]
      : [],
  };
}
export function seed(mode: Scenario): State {
  const active = mode !== "registration",
    results = mode === "results";
  const s: State = {
    version: 0,
    profiles: {},
    entries: {},
    apps: {},
    topics: {},
    start: day(-10),
    end: day(active ? -3 : 7),
    courseEnd: day(22),
    criteria: { min: 4, max: 6, required: [] },
    locked: active,
    leaders: { "05": "binh", "02": "long" },
    projects: {},
  };
  [
    "Hệ thống đặt lịch phòng thí nghiệm",
    "Ứng dụng quản lý thư viện số",
    "Chatbot tư vấn tuyển sinh",
    "Ứng dụng chấm công bằng mã QR",
    "Nền tảng chia sẻ tài liệu học tập",
  ].forEach((title, i) => {
    s.topics["DT" + (i + 1)] = {
      title,
      field: ["Web", "Web", "AI / Dữ liệu", "Mobile", "Web"][i],
      capacity: [3, 2, 1, 2, 2][i],
      requirements: "Khảo sát yêu cầu, xây dựng ứng dụng và kiểm thử.",
    };
  });
  studentIds.forEach((id, i) => {
    if (active || id !== "thao") s.profiles[id] = profile(id);
    if (!active && ["an", "thao"].includes(id)) return;
    s.entries[id] = {
      group:
        i < 5 ? (active || i <= 2 ? "05" : "") : active || i < 9 ? "02" : "",
      role: roles[[0, 2, 1, 4, 3][i % 5]],
      preference: i < 5 ? "DT1" : "DT3",
      note: "",
    };
  });
  for (const g of ["05", "02"]) {
    const topic = g === "05" ? "DT1" : "DT3";
    if (active || g === "02")
      s.apps[g] = {
        representative: s.leaders[g],
        choice: { topic, proposal: "", detail: "" },
        status: active ? "Đã chốt" : "Chờ xử lý",
        feedback: "",
      };
    if (!active) continue;
    const p = (s.projects[g] = project(topic, g, day(12)));
    const ids = members(s, g);
    const titles = [
      "Viết test cho luồng đặt lịch",
      "Tối ưu truy vấn lịch tuần",
      "API đặt lịch phòng",
      "Màn hình lịch theo tuần",
      "Đăng nhập SSO trường",
      "Seed dữ liệu phòng lab",
      "Thiết kế cơ sở dữ liệu",
      "Đặc tả use case",
    ];
    titles.forEach((name, i) => {
      const owner = ids[[4, 1, 0, 2, 3, 0, 0, 3][i]];
      const done = i >= 6 || results;
      const status = done || i >= 4 ? "Đã thực hiện" : "Đang làm";
      const id = "TM-" + [31, 35, 24, 27, 22, 25, 19, 15][i];
      p.tasks.push({
        id,
        title:
          g === "05"
            ? name
            : [
                "Test truy vấn",
                "Tối ưu mô hình",
                "API dữ liệu",
                "Giao diện chat",
                "Đăng nhập",
                "Nạp dữ liệu",
                "Thiết kế CSDL",
                "Phân tích yêu cầu",
              ][i],
        week: 14,
        due: day([5, 7, 2, -1, 3, 4, -4, -5][i]),
        owner: i === 1 && !results ? "" : owner,
        position: s.entries[owner].role,
        accepted: i > 1 || results,
        details:
          i === 2 && g === "05"
            ? "Xây dựng API tạo, hủy và xem lịch. Kiểm tra trùng khung giờ."
            : g === "05"
              ? name
              : "",
        version: 1,
        history: ["Tạo nhiệm vụ · " + fmtSeed()],
        updates:
          i > 1 || results
            ? [
                {
                  status,
                  note:
                    status === "Đang làm"
                      ? "Đã triển khai bản đầu tiên."
                      : "Đã kiểm thử.",
                  author: owner,
                  id: 1,
                  time: stamp(),
                },
              ]
            : [],
        approved: done ? 1 : undefined,
        reports:
          i >= 4 || results
            ? [
                {
                  author: owner,
                  body: "Đã hoàn tất và kiểm thử.",
                  commit: id + " · 7c2e9b" + i,
                  approved: done,
                  comments: [],
                },
              ]
            : [],
      });
    });
    p.next = 36;
    p.rounds.push({
      title: "Đợt #1 – Giữa kỳ",
      start: day(-8),
      end: day(results ? -1 : 6),
      criteria,
      max: 5,
      confirmed: results,
      closed: results,
      forms: ids.flatMap((from, i) =>
        ids
          .filter(
            (to, j) =>
              from !== to &&
              (results ? i !== 1 || j !== 2 : i !== 0 || j === 1),
          )
          .map((to) => ({
            from,
            to,
            scores:
              ids.indexOf(to) === 0
                ? [5, 4, 4, 5, 4]
                : [
                    4 + (ids.indexOf(to) % 2),
                    3 + (i % 3),
                    4,
                    5 - (ids.indexOf(to) % 2),
                    3 + (ids.indexOf(to) % 3),
                  ],
            comment: "",
          })),
      ),
    });
  }
  if (results) {
    conclude(
      s,
      "05",
      Object.fromEntries(
        members(s, "05").map((i, n) => [i, [8, 9, 7.5, 8.5, 9][n]]),
      ),
    );
    s.projects["05"].summary!.published = day(5);
  }
  return s;
}
function fmtSeed() {
  return day(-7).split("-").reverse().join("/");
}
