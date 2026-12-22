// UC06 container: loads data, keeps loading / empty / error state and exposes the events D's
// ui/ needs (GV-06, GV-06M, GV-06R, SV-06, SV-06F).
import { useCallback, useEffect, useState } from "react";
import { reviewApi, type Api, type FormInput, type FormView, type RoundDetails, type ReviewRound, type WindowInput } from "./api/review";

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

const noRounds = (d: ReviewRound[]) => d.length === 0;
const noRecipients = (d: FormView) => d.recipients.length === 0;
const noForms = (d: RoundDetails) => d.forms.length === 0;

/** GV and team: rounds of a project; GV opens a round (GV-06, GV-06M). */
export function useReviewRounds(api: Api, project: string) {
  const r = reviewApi(api);
  const [rounds, reload] = useLoad(useCallback(() => r.list(project), [api, project]), noRounds);
  return { rounds, reload, open: (window: WindowInput) => act(() => r.open(project, window), reload) };
}

/** SV/NT: teammates to review, criteria and own forms (SV-06, SV-06F). */
export function useMyReviewForm(api: Api, round: string) {
  const r = reviewApi(api);
  const [form, reload] = useLoad(useCallback(() => r.form(round), [api, round]), noRecipients);
  const sent = (recipient: string) =>
    form.state === "ready" && form.data.submitted.some((f) => f.recipientId === recipient);
  return {
    form,
    reload,
    sent,
    // first form for a teammate is POSTed, later edits are PUT
    send: (input: FormInput) =>
      act(() => (sent(input.recipient) ? r.revise(round, input) : r.submit(round, [input])), reload),
  };
}

/** GV: results, missing reviews and round actions (GV-06R). */
export function useRoundResults(api: Api, round: string) {
  const r = reviewApi(api);
  const [details, reload] = useLoad(useCallback(() => r.details(round), [api, round]), noForms);
  return {
    details,
    reload,
    close: () => act(() => r.close(round), reload),
    aggregate: () => act(() => r.aggregate(round), reload),
    confirm: () => act(() => r.confirm(round), reload),
  };
}
