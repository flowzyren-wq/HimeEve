import React, { useEffect, useId, useRef, type ReactNode } from "react";

export interface DialogModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  role?: "dialog" | "alertdialog";
  children: ReactNode;
  footer?: ReactNode;
}

export function DialogModal({
  open,
  onClose,
  title,
  description,
  role = "dialog",
  children,
  footer,
}: DialogModalProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const descId = useId();

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    if (open && !dialog.open) {
      dialog.showModal();
    } else if (!open && dialog.open) {
      dialog.close();
    }
  }, [open]);

  return (
    <dialog
      ref={dialogRef}
      role={role}
      aria-labelledby={titleId}
      aria-describedby={description ? descId : undefined}
      onClose={onClose}
      onClick={(e) => {
        // Light-dismiss on backdrop click for standard dialogs (never alertdialog!)
        if (role === "dialog" && e.target === dialogRef.current) {
          onClose();
        }
      }}
      className="pristine-dialog"
    >
      <div className="pristine-dialog__panel">
        <header className="pristine-dialog__header">
          <h2 id={titleId} className="pristine-dialog__title">{title}</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="pristine-icon-btn"
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true">
              <path d="M6 6l12 12M18 6 6 18" strokeLinecap="round" />
            </svg>
          </button>
        </header>
        {description && <p id={descId} className="pristine-dialog__desc">{description}</p>}
        <div className="pristine-dialog__body">{children}</div>
        {footer && <footer className="pristine-dialog__footer">{footer}</footer>}
      </div>
    </dialog>
  );
}
