// PRISTINE Zero-Dependency Accessible Web Components (Tabs + CopyButton)

export class PristineCopyButton extends HTMLElement {
  connectedCallback() {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "pristine-copy-btn";
    const idleLabel = this.getAttribute("label") || "Copy";
    const doneLabel = this.getAttribute("copied-label") || "Copied";
    btn.textContent = idleLabel;

    btn.addEventListener("click", async () => {
      const targetId = this.getAttribute("target-id");
      const text = targetId ? document.getElementById(targetId)?.textContent || "" : this.getAttribute("value") || "";
      if (!text) return;
      await navigator.clipboard.writeText(text.trim());
      btn.textContent = doneLabel;
      btn.dataset.copied = "true";
      window.setTimeout(() => {
        btn.textContent = idleLabel;
        delete btn.dataset.copied;
      }, 1800);
    });
    this.replaceChildren(btn);
  }
}

if (!customElements.get("pristine-copy-button")) {
  customElements.define("pristine-copy-button", PristineCopyButton);
}
