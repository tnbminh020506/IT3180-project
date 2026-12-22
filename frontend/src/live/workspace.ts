import { createContext, useContext, useEffect, useState } from "react";
import { enc, explain, type Api } from "./api.ts";
type Named = { id: string; name: string };
type Course = Named & { managerId: string; instructorId: string };
type Me = {
  id: string;
  student_id: string | null;
  full_name: string;
  has_profile: boolean;
};
export type WindowInfo = { id: string; openedAt: string; closedAt: string };
type Round = WindowInfo & { criteria: { size: number } };
type Topics = WindowInfo & {
  formationRoundId: string;
  allowProposals: boolean;
};
type Topic = Named & { teamLimit: number; requirements: string };
export type Entry = {
  student_id: string;
  full_name: string;
  application_id: string | null;
  preferred_role: string;
  preferred_topic_id: string;
  preference: string;
  member_id: string;
  team_role: string;
};
export type Application = Named & {
  sender_id: string;
  topic_id: string;
  status: string;
  team_id: string;
  project_id: string;
  project_status: string;
  proposal_id: string;
  content: string;
  feedback: string;
};
type Directory = {
  entries: Entry[];
  applications: Application[];
  finalized: boolean;
};
export type Task = {
  id: string;
  title: string;
  week: number;
  position: string;
  deadline: string;
  reported_status: string;
  approval_status: string;
  member_id: string;
  accepted_at: string;
  version: number;
  percentage: number;
  update_id: string;
  note: string;
  result: string;
};
type Board = {
  tasks: Task[];
  comments: { full_name: string; text: string; at: string }[];
  reports: { id: string; published_at: string; appeal_until: string }[];
};
export type Selection = { course?: string; round?: string; project?: string };
export const dateTime = (s: string) =>
  new Date(s).toLocaleString("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
  });
export const local = (s?: string, days = 0) => {
  const d = s ? new Date(s) : new Date(Date.now() + days * 86400000);
  return new Date(+d - d.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 16);
};
export const iso = (s: string) => new Date(s).toISOString();
export const open = (w?: WindowInfo) =>
  !!w &&
  Date.parse(w.openedAt) <= Date.now() &&
  Date.parse(w.closedAt) > Date.now();
export const byNewest = (a: WindowInfo, b: WindowInfo) =>
  Date.parse(b.openedAt) - Date.parse(a.openedAt);
export async function loadWorkspace(api: Api, selection: Selection) {
  const [me, courses] = await Promise.all([
    api<Me>("/me"),
    api<Course[]>("/courses"),
  ]);
  const course = courses.find((c) => c.id === selection.course) ?? courses[0];
  if (!course) throw new Error("Tài khoản chưa có học phần.");
  const manager = course.managerId === me.id,
    teacher = course.instructorId === me.id,
    student = !manager && !teacher;
  const coursePath = "/courses/" + enc(course.id);
  const windows = await api<{ formation: Round[]; topics: Topics[] }>(
    coursePath + "/rounds",
  );
  const rounds = windows.formation.sort(byNewest);
  const round = rounds.find((r) => r.id === selection.round) ?? rounds[0];
  const topicWindow = windows.topics.find(
    (t) => t.formationRoundId === round?.id,
  );
  const roundPath = round ? "/rounds/" + enc(round.id) : "";
  const catalogPath = topicWindow ? "/topic-rounds/" + enc(topicWindow.id) : "";
  const [directory, topics] = await Promise.all([
    round
      ? api<Directory>(roundPath + "/directory")
      : { entries: [], applications: [], finalized: false },
    topicWindow ? api<Topic[]>(catalogPath + "/topics") : [],
  ]);
  const { applications, entries, finalized } = directory;
  const mine = student
    ? entries.find((e) => e.student_id === me.student_id)
    : undefined;
  const own = applications.find((a) => a.id === mine?.application_id);
  const projects = applications.filter(
    (a) => a.project_id && (teacher || (student && a === own)),
  );
  const project =
    projects.find((a) => a.project_id === selection.project) ?? projects[0];
  const projectPath = project ? "/projects/" + enc(project.project_id) : "";
  const board: Board = project
    ? await api<Board>(projectPath + "/board")
    : { tasks: [], comments: [], reports: [] };
  const members = entries.filter((e) => e.application_id === project?.id);
  const name = (id: string) =>
    members.find((m) => m.member_id === id)?.full_name ?? "Chưa phân công";
  const topicName = (a: Application) =>
    topics.find((t) => t.id === a.topic_id)?.name ??
    a.content ??
    "Chưa chọn đề tài";
  return {
    me,
    course,
    courses,
    manager,
    teacher,
    student,
    rounds,
    round,
    topicWindow,
    topics,
    coursePath,
    roundPath,
    catalogPath,
    applications,
    entries,
    finalized,
    mine,
    own,
    projects,
    project,
    projectPath,
    board,
    members,
    name,
    topicName,
    leader: mine?.team_role === "LEADER",
    active: project?.project_status === "ACTIVE",
  };
}
export type Workspace = Awaited<ReturnType<typeof loadWorkspace>>;
export const LiveContext = createContext<
  Workspace & {
    api: Api;
    revision: number;
    go: (page: string) => void;
    run: (path: string, data?: unknown, method?: string) => Promise<boolean>;
    download: (path: string, file: string) => void;
  }
>(null!);
export const useLive = () => useContext(LiveContext);
export function useQuery<T>(path?: string) {
  const { api, revision } = useLive();
  const [state, set] = useState<{ path: string; data?: T; error?: string }>();
  useEffect(() => {
    if (!path) return;
    let active = true;
    api<T>(path)
      .then((data) => {
        if (active) set({ path, data });
      })
      .catch((e) => {
        if (active) set({ path, error: explain(e) });
      });
    return () => {
      active = false;
    };
  }, [api, path, revision]);
  return state?.path === path ? state : undefined;
}
