// UC05 API (docs/guide/uc05-api.md). `Api` is the shared client from D: same shape as
// ProjectManagementFrontend live/api.ts client(token).api.
export type Api = <T = void>(path: string, method?: string, data?: unknown) => Promise<T>;

export type ReportedStatus = "NOT_STARTED" | "IN_PROGRESS" | "DONE";
export type ApprovalStatus = "OPEN" | "PENDING" | "APPROVED";

export type TaskState = {
  id: string;
  projectId: string;
  title: string;
  deadline: string;
  version: number;
  reportedStatus: ReportedStatus;
  approvalStatus: ApprovalStatus;
};
export type ProgressUpdate = {
  id: string;
  taskId: string;
  updatedBy: string;
  reportedStatus: ReportedStatus;
  note: string | null;
  result: string | null;
  at: string;
  percentage: number | null;
};
export type ProgressComment = { id: string; projectId: string; authorId: string; text: string; at: string };
export type ProgressSummary = { total: number; completed: number; overdue: TaskState[] };
export type ProgressView = { summary: ProgressSummary; comments: ProgressComment[] };
export type Assignment = { memberId: string; acceptedAt: string | null; finishedAt: string | null };
export type TaskHistory = { task: TaskState; assignment: Assignment | null; updates: ProgressUpdate[] };
export type UpdateInput = {
  status: ReportedStatus;
  note?: string;
  result?: string;
  percentage?: number | null;
};

const id = encodeURIComponent;

export const progressApi = (api: Api) => ({
  view: (project: string) => api<ProgressView>(`/projects/${id(project)}/progress`),
  comment: (project: string, text: string) =>
    api<ProgressComment>(`/projects/${id(project)}/comments`, "POST", text),
  record: (task: TaskState, input: UpdateInput) =>
    api<{ task: TaskState; update: ProgressUpdate }>(
      `/tasks/${id(task.id)}/updates?version=${task.version}`,
      "POST",
      input,
    ),
  approve: (task: TaskState, updateId: string) =>
    api<TaskState>(
      `/tasks/${id(task.id)}/approve?version=${task.version}&updateId=${id(updateId)}`,
      "POST",
    ),
  // Served by UC04's controller, which calls ProgressQueryService (as in ProjectManagementBackend).
  myTasks: (project: string) => api<TaskState[]>(`/projects/${id(project)}/tasks?filter=mine`),
  pending: (project: string) =>
    api<{ task: TaskState; latest: ProgressUpdate }[]>(`/projects/${id(project)}/tasks?filter=pending`),
  history: (task: string) => api<TaskHistory>(`/tasks/${id(task)}`),
});
