# AI-Native Interfaces: Streaming, Citations, Tool Progress & Diff Review

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[MUST]` when building chat, copilot, RAG, or agentic product surfaces  
**Related:** [../templates/starters/ai-diff-review-studio.html](../templates/starters/ai-diff-review-studio.html), [../humanizer/epistemic-honesty-and-judgment.md](../humanizer/epistemic-honesty-and-judgment.md)

---

## 1. Streaming Token UX & Smart Scroll-Lock (`[MUST]`)

The single most frustrating bug in AI chat/agent interfaces is **unconditional `scrollTop = scrollHeight` on every streamed token**, which yanks the viewport downward while the user is trying to read the top of the response!

### Exact Smart Scroll-Lock Algorithm
```ts
function createStreamScrollController(scroller: HTMLElement) {
  let pinnedToBottom = true;
  const STICKY_THRESHOLD_PX = 48;

  scroller.addEventListener("scroll", () => {
    const distanceFromBottom =
      scroller.scrollHeight - scroller.scrollTop - scroller.clientHeight;
    pinnedToBottom = distanceFromBottom <= STICKY_THRESHOLD_PX;
  }, { passive: true });

  return {
    onChunkAppended() {
      if (pinnedToBottom) {
        scroller.scrollTop = scroller.scrollHeight;
      }
    },
    isPinned: () => pinnedToBottom,
    scrollToBottom() {
      pinnedToBottom = true;
      scroller.scrollTo({ top: scroller.scrollHeight, behavior: "smooth" });
    },
  };
}
```
- When `!pinnedToBottom` during an active stream, display a compact floating pill above the composer: **`↓ Jump to latest`** (`min-height: 36px`).
- **`[MUST]` Always provide an immediate `Stop generating` button** (`Escape` / click) wired to `AbortController.abort()` during streaming, preserving partial output cleanly without throwing an unhandled error banner!

---

## 2. Prompt Composer, Citations & Tool-Call Transparency

1. **Multiline Composer (`<textarea>`):**
   - `Enter` submits; `Shift+Enter` inserts newline (except on mobile touch screens where virtual keyboard `Return` should insert newline and explicit `Send` button submits, or clearly respect platform convention!).
   - Auto-grow height smoothly from `1` row (`44px`) up to `max-height: 220px`, then scroll internally.
2. **Collapsible Tool-Call / Reasoning Drawers:**
   - Keep multi-step agent tool executions (`Searched 12 docs · Queried SQL schema · 1.4s`) inside a compact, inspectable `<details>` disclosure—never dump 400 lines of raw JSON tool payloads inline over the user's answer, yet never hide what actions the agent took!
3. **Verifiable Source Citations:**
   - Render numbered citation pills (`[1] runbook-db.md:42`) that open a side preview or highlight the exact source passage on click/focus.
4. **Human-in-the-Loop Approval Gates:**
   - Before an agent executes destructive, external, or paid actions (`Send email to 420 customers`, `Drop staging table`), pause with a structured **Action Review Card** showing exact diff/recipients + `[Edit parameters]` + `[Cancel]` + `[Approve & run]`.
