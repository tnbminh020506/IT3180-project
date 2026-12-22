import { type Scenario, type State, type Act, check } from "./domain.ts";
import { seed } from "./demo.ts";
const database = new Promise<IDBDatabase>((resolve, reject) => {
  const req = indexedDB.open("teammatch-demo-v1", 1);
  req.onupgradeneeded = () => req.result.createObjectStore("scenarios");
  req.onsuccess = () => resolve(req.result);
  req.onerror = () => reject(req.error);
});
// Read and change the same version in one transaction, including local attachments.
export async function transact(mode: Scenario, expected?: number, act?: Act) {
  const db = await database;
  return new Promise<State>((resolve, reject) => {
    const tx = db.transaction("scenarios", "readwrite");
    const store = tx.objectStore("scenarios"),
      req = store.get(mode);
    let state: State;
    tx.oncomplete = () => resolve(state);
    tx.onabort = () => reject(tx.error ?? new Error("Không lưu được dữ liệu."));
    req.onsuccess = () => {
      try {
        state = req.result ?? seed(mode);
        if (act) {
          check(
            expected === state.version,
            "Dữ liệu đã thay đổi ở tab khác. Hãy tải lại trang.",
          );
          act(state);
          state.version++;
        }
        if (!req.result || act) store.put(state, mode);
      } catch (e) {
        tx.abort();
        reject(e);
      }
    };
  });
}
