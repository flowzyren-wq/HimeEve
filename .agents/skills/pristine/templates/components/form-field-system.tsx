import React, { useId, useState } from "react";

export interface ValidatedFieldProps {
  label: string;
  name: string;
  hint?: string;
  type?: "text" | "email" | "url" | "tel";
  inputMode?: "text" | "email" | "url" | "tel" | "numeric" | "decimal";
  autoComplete?: string;
  validate: (value: string) => string | undefined;
  defaultValue?: string;
}

export function ValidatedField({
  label,
  name,
  hint,
  type = "text",
  inputMode,
  autoComplete,
  validate,
  defaultValue = "",
}: ValidatedFieldProps) {
  const [value, setValue] = useState(defaultValue);
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);

  const id = useId();
  const hintId = `${id}-hint`;
  const errId = `${id}-err`;

  const handleChange = (next: string) => {
    setValue(next);
    // Reward Early: clear existing error immediately once input becomes valid!
    if (touched && error) {
      setError(validate(next));
    }
  };

  const handleBlur = () => {
    setTouched(true);
    if (value.trim().length > 0) {
      setError(validate(value));
    }
  };

  const describedBy = [hint ? hintId : null, error ? errId : null].filter(Boolean).join(" ") || undefined;

  return (
    <div className="pristine-field">
      <label htmlFor={id} className="pristine-field__label">{label}</label>
      {hint && <p id={hintId} className="pristine-field__hint">{hint}</p>}
      <input
        id={id}
        name={name}
        type={type}
        inputMode={inputMode}
        autoComplete={autoComplete}
        value={value}
        onChange={(e) => handleChange(e.target.value)}
        onBlur={handleBlur}
        aria-invalid={Boolean(error)}
        aria-describedby={describedBy}
        className={error ? "pristine-input is-error" : "pristine-input"}
      />
      {error && <p id={errId} role="alert" className="pristine-field__error">{error}</p>}
    </div>
  );
}
