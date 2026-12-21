import s from './glass.module.css'

export default function GlassSurface({
  as: Component = 'div',
  strong = false,
  padded = true,
  className = '',
  children,
  ...props
}) {
  const classes = [
    s.surface,
    strong ? s.strong : '',
    padded ? s.padded : '',
    className,
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <Component className={classes} {...props}>
      {children}
    </Component>
  )
}
