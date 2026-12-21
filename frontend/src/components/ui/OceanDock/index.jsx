import React, { useEffect, useState, useRef } from 'react'
import LiquidGlass from 'liquid-glass-react'
import '../../../styles/ocean.css'
import s from './dock.module.css'

// Keep the actual navigation mounted across all material changes.
export default function OceanDock({children, mode='css', label='Điều hướng chính'}) {
  const host = useRef(null)
  const [effect, setEffect] = useState('solid')
  useEffect(() => {
    const solid = matchMedia('(prefers-reduced-transparency: reduce), (forced-colors: active)')
    const calm = matchMedia('(prefers-reduced-motion: reduce)')
    function sync() {
      const blur = CSS.supports('backdrop-filter','blur(1px)') ||
        CSS.supports('-webkit-backdrop-filter','blur(1px)')
      setEffect(!blur || solid.matches || mode === 'solid' ? 'solid' :
        mode === 'liquid' && !calm.matches ? 'liquid' : 'css')
    }
    sync()
    const queries = [solid, calm]
    queries.forEach(q => q.addEventListener('change', sync))
    return () => queries.forEach(q => q.removeEventListener('change', sync))
  }, [mode])
  return <nav ref={host} className={s.dock} aria-label={label} data-material={effect}>
    {effect === 'liquid' && <div aria-hidden="true" className={s.decor}>
      <LiquidGlass style={{position:'absolute',top:'50%',left:'50%',lineHeight:0}} mouseContainer={host}
        padding="0px" cornerRadius={32} blurAmount={0.12} mode="standard"
        displacementScale={38} saturation={125} elasticity={0} aberrationIntensity={1}>
        <span className={s.measure} />
      </LiquidGlass>
    </div>}
    <div className={s.actions}>{children}</div>
  </nav>
}
