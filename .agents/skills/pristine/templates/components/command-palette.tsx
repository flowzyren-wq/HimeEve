import React, { useEffect, useId, useMemo, useRef, useState } from "react";

export interface CommandItem {
  id: string;
  label: string;
  group: string;
  shortcut?: string;
  keywords?: string[];
  onSelect: () => void;
}

export function CommandPalette({ items }: { items: CommandItem[] }) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);
  const dialogRef = useRef<HTMLDialogElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const listId = useId();

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setOpen((prev) => !prev);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  useEffect(() => {
    const d = dialogRef.current;
    if (!d) return;
    if (open && !d.open) {
      setQuery("");
      setActiveIndex(0);
      d.showModal();
      inputRef.current?.focus();
    } else if (!open && d.open) {
      d.close();
    }
  }, [open]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return items;
    return items
      .map((item) => {
        const title = item.label.toLowerCase();
        const kw = (item.keywords || []).join(" ").toLowerCase();
        const score = title === q ? 100 : title.startsWith(q) ? 80 : title.includes(q) ? 50 : kw.includes(q) ? 30 : 0;
        return { item, score };
      })
      .filter((x) => x.score > 0)
      .sort((a, b) => b.score - a.score)
      .map((x) => x.item);
  }, [items, query]);

  const activeItem = filtered[activeIndex];

  return (
    <dialog ref={dialogRef} aria-label="Command menu" onClose={() => setOpen(false)} className="cmd-dialog">
      <div className="cmd-search-wrap">
        <input
          ref={inputRef}
          type="text"
          role="combobox"
          aria-expanded={open}
          aria-controls={listId}
          aria-activedescendant={activeItem ? `cmd-opt-${activeItem.id}` : undefined}
          aria-autocomplete="list"
          placeholder="Jump to view or run command…"
          value={query}
          onChange={(e) => {
            setQuery(e.target.value);
            setActiveIndex(0);
          }}
          onKeyDown={(e) => {
            if (e.key === "ArrowDown") {
              e.preventDefault();
              setActiveIndex((i) => (filtered.length ? (i + 1) % filtered.length : 0));
            } else if (e.key === "ArrowUp") {
              e.preventDefault();
              setActiveIndex((i) => (filtered.length ? (i - 1 + filtered.length) % filtered.length : 0));
            } else if (e.key === "Enter" && activeItem) {
              e.preventDefault();
              setOpen(false);
              activeItem.onSelect();
            }
          }}
          className="cmd-input"
        />
      </div>
      <ul id={listId} role="listbox" className="cmd-list">
        {filtered.length === 0 ? (
          <li role="status" className="cmd-empty">
            No commands match "{query}". Try searching by page or action name.
          </li>
        ) : (
          filtered.map((item, idx) => (
            <li
              key={item.id}
              id={`cmd-opt-${item.id}`}
              role="option"
              aria-selected={idx === activeIndex}
              onMouseEnter={() => setActiveIndex(idx)}
              onClick={() => {
                setOpen(false);
                item.onSelect();
              }}
              className={idx === activeIndex ? "cmd-option is-active" : "cmd-option"}
            >
              <span className="cmd-option__group">{item.group}</span>
              <span className="cmd-option__label">{item.label}</span>
              {item.shortcut && <kbd className="cmd-kbd">{item.shortcut}</kbd>}
            </li>
          ))
        )}
      </ul>
    </dialog>
  );
}
