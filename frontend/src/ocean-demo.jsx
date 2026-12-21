import React, {useState} from 'react'
import {createRoot} from 'react-dom/client'
import {Compass, Route} from 'lucide-react'
import OceanDock from './components/ui/OceanDock'
import './ocean-demo.css'

function Demo() {
  const [mode, change] = useState('liquid')
  const [trips, show] = useState(false)
  return <main className="sample">
    <header><strong>TravelMate</strong>
      <label>Hiệu ứng <select value={mode} onChange={e=>change(e.target.value)}>
        <option value="liquid">Liquid</option><option value="css">CSS</option>
        <option value="solid">Nền đặc</option>
      </select></label>
    </header>
    <section aria-live="polite">
      <small>ĐÀ NẴNG &nbsp; / &nbsp; BẢN MẪU</small>
      <h1>{trips ? 'Chuyến đi của tôi' : 'Khám phá Đà Nẵng'}</h1>
      <p>{trips ? 'Ngày 1 · 08:15 – 09:15' : 'Văn hóa · 60 phút'}</p>
      <strong>Bảo tàng Điêu khắc Chăm</strong>
      <p>Phí tham quan mẫu · 60.000 ₫</p>
    </section>
    <footer><OceanDock mode={mode}>
      <button type="button" aria-pressed={!trips} onClick={()=>show(false)}><Compass size={18}/>Khám phá</button>
      <button type="button" aria-pressed={trips} onClick={()=>show(true)}><Route size={18}/>Chuyến đi</button>
    </OceanDock></footer>
  </main>
}
createRoot(document.getElementById('root')).render(<React.StrictMode><Demo/></React.StrictMode>)
