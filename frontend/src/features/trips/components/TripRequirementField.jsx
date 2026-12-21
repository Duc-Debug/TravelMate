import { cloneElement, useId } from 'react'
import FormField from '../../../shared/ui/FormField.jsx'

export default function TripRequirementField({ label, error, children }) {
  const labelId = useId()
  const errorId = useId()
  return (
    <FormField label={<span id={labelId}>{label}</span>} error={error} errorId={errorId}>
      {cloneElement(children, {
        'aria-labelledby': labelId,
        'aria-invalid': Boolean(error),
        'aria-describedby': error ? errorId : undefined,
      })}
    </FormField>
  )
}
