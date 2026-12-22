// UC06 API (docs/guide/uc06-api.md). `Api` is the shared client from D: same shape as
// ProjectManagementFrontend live/api.ts client(token).api.
export type Api = <T = void>(path: string, method?: string, data?: unknown) => Promise<T>;

export type RoundStatus = "OPEN" | "AGGREGATED" | "CONFIRMED";
export type ReviewRound = {
  id: string;
  projectId: string;
  openedAt: string;
  closedAt: string;
  status: RoundStatus;
  confirmedAt: string | null;
};
export type Criterion = { id: string; roundId: string; name: string; required: boolean; maxScore: number; weight: number };
export type Member = { id: string; studentId: string; fullName: string };
export type ReviewForm = { id: string; roundId: string; senderId: string; recipientId: string; comment: string | null; sentAt: string };
export type ReviewDetail = { id: string; formId: string; criterionId: string; score: number };
export type ReviewResult = {
  id: string;
  roundId: string;
  memberId: string;
  aggregateScore: number | null;
  receivedCount: number;
  expectedReviewCount: number;
};
export type CriterionResult = { id: string; resultId: string; criterionId: string; aggregateScore: number | null; validReviewCount: number };
export type FormView = {
  round: ReviewRound;
  criteria: Criterion[];
  recipients: Member[];
  submitted: ReviewForm[];
  details: ReviewDetail[];
};
export type RoundDetails = {
  round: ReviewRound;
  criteria: Criterion[];
  forms: ReviewForm[];
  scores: ReviewDetail[];
  results: ReviewResult[];
  parts: CriterionResult[];
  missing: { sender: string; recipient: string }[];
};
export type CriterionInput = { name: string; required: boolean; maxScore: number; weight?: number };
export type WindowInput = { from: string; until: string; criteria: CriterionInput[] };
export type FormInput = { recipient: string; scores: Record<string, number>; comment?: string };

const id = encodeURIComponent;

export const reviewApi = (api: Api) => ({
  open: (project: string, window: WindowInput) =>
    api<ReviewRound>(`/projects/${id(project)}/reviews`, "POST", window),
  list: (project: string) => api<ReviewRound[]>(`/projects/${id(project)}/reviews`),
  form: (round: string) => api<FormView>(`/reviews/${id(round)}/form`),
  submit: (round: string, forms: FormInput[]) => api(`/reviews/${id(round)}/form`, "POST", forms),
  revise: (round: string, form: FormInput) => api(`/reviews/${id(round)}/form`, "PUT", form),
  details: (round: string) => api<RoundDetails>(`/reviews/${id(round)}`),
  close: (round: string) => api(`/reviews/${id(round)}/close`, "POST"),
  aggregate: (round: string) => api<ReviewResult[]>(`/reviews/${id(round)}/aggregate`, "POST"),
  confirm: (round: string) => api(`/reviews/${id(round)}/confirm`, "POST"),
});
