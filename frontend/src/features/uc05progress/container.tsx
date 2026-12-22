// UC05 container: loads data, keeps loading / empty / error state and exposes the events D's
// ui/ needs. D renders it, e.g. <ProgressScreen {...useProgress(api, project)} />.
import { useCallback, useEffect, useState } from "react";
import {
  progressApi,
  type Api,
  type ProgressUpdate,
  type ProgressView,
  type TaskState,
  type UpdateInput,
} from "./api/progress";

export type Load<T> =
  | { state: "loading" }
  | { state: "error"; error: string }
  | { state: "ready"; data: T; empty: boolean };

function useLoad<T>(load: () => Promise<T>, isEmpty: (data: T) => boolean) {
  const [value, setValue] = useState<Load<T>>({ state: "loading" });
  const reload = useCallback(() => {
    load().then(
      (data) => setValue({ state: "ready", data, empty: isEmpty(data) }),
      (e: Error) => setValue({ state: "error", error: e.message }),
    );
  }, [load, isEmpty]);
  useEffect(reload, [reload]);
  return [value, reload] as const;
}

const noTasks = (d: { length: number }) => d.length === 0;
const noProgress = (d: ProgressView) => d.summary.total === 0 && d.comments.length === 0;

/** Runs an action, reloads on success and returns the error message on failure (form input is kept). */
async function act(run: () => Promise<unknown>, reload: () => void) {
  try {
    await run();
    reload();
    return null;
  } catch (e) {
    return (e as Error).message;
  }
}

/** SV: own tasks and progress updates (SV-04D). */
export function useMyTasks(api: Api, project: string) {
  const p = progressApi(api);
  const [tasks, reload] = useLoad(useCallback(() => p.myTasks(project), [api, project]), noTasks);
  return {
    tasks,
    reload,
    update: (task: TaskState, input: UpdateInput) => act(() => p.record(task, input), reload),
  };
}

/** NT: tasks waiting for approval (NT-05). */
export function usePendingApprovals(api: Api, project: string) {
  const p = progressApi(api);
  const [pending, reload] = useLoad(useCallback(() => p.pending(project), [api, project]), noTasks);
  return {
    pending,
    reload,
    approve: (task: TaskState, latest: ProgressUpdate) => act(() => p.approve(task, latest.id), reload),
  };
}

/** GV (and team, manager read-only): progress, overdue tasks and comments (GV-05D). */
export function useProgress(api: Api, project: string) {
  const p = progressApi(api);
  const [view, reload] = useLoad(useCallback(() => p.view(project), [api, project]), noProgress);
  return {
    view,
    reload,
    comment: (text: string) => act(() => p.comment(project, text), reload),
  };
}
