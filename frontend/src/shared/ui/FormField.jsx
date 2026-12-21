export default function FormField({ label, error, errorId, children }) {
  return (
    <>
      <label className="form-field">
        {label}
        {children}
      </label>
      {error && <p id={errorId} className="field-error">{error}</p>}
    </>
  )
}
