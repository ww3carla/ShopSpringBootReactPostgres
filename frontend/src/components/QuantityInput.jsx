import React, { useEffect, useState } from 'react';

// The typed text is kept separately, so the field can be empty while the user is typing.
export default function QuantityInput({ value, max, label, disabled, onChange }) {
  const [text, setText] = useState(String(value));

  useEffect(() => setText(String(value)), [value]);

  const commit = (next) => {
    const quantity = Number.isInteger(next) ? Math.min(Math.max(next, 1), Math.max(max, 1)) : value;
    setText(String(quantity));
    if (quantity !== value) onChange(quantity);
  };

  const button = 'w-8 h-8 border border-gray-300 rounded text-gray-700 hover:bg-gray-100 disabled:opacity-40';

  return (
    <div className="flex items-center gap-1">
      <button type="button" className={button} aria-label={`Scade cantitatea pentru ${label}`}
              disabled={disabled || value <= 1} onClick={() => commit(value - 1)}>−</button>
      <input
        type="number" min="1" max={max} value={text} disabled={disabled}
        aria-label={`Cantitate ${label}`}
        className="w-16 h-8 border border-gray-300 rounded text-center"
        onChange={e => setText(e.target.value)}
        onBlur={() => commit(parseInt(text, 10))}
        onKeyDown={e => e.key === 'Enter' && commit(parseInt(text, 10))}
      />
      <button type="button" className={button} aria-label={`Crește cantitatea pentru ${label}`}
              disabled={disabled || value >= max} onClick={() => commit(value + 1)}>+</button>
    </div>
  );
}
