import Button from '../../../components/ui/Button'
import Dialog from '../../../components/ui/Dialog'
import styles from './Catalog.module.css'

export default function ConfirmDeactivateModal({ target, pending, error, onConfirm, onCancel }) {
  const isCity = target.resource === 'cities'

  return (
    <Dialog
      open={Boolean(target)}
      onClose={() => {
        if (!pending) onCancel()
      }}
      title={`Ngừng sử dụng ${isCity ? 'thành phố' : 'điểm tham quan'}?`}
    >
      <div className="stack">
        <div>
          <span className="badge badge-warning">Xác nhận thao tác</span>
        </div>
        <p className="alert alert-warning">
          <strong>{target.item.name}</strong> sẽ được ẩn khỏi danh mục lập lịch mới. Các chuyến đi
          đã lưu trước đó vẫn được giữ nguyên.
        </p>
        {error?.message && (
          <p className="alert alert-danger" role="alert">
            {error.message}
          </p>
        )}
        <div className={styles.modalActions}>
          <Button variant="ghost" disabled={pending} onClick={onCancel}>
            Hủy
          </Button>
          <Button
            variant="destructive"
            loading={pending}
            onClick={onConfirm}
          >
            {pending ? 'Đang xử lý…' : 'Xác nhận ngừng sử dụng'}
          </Button>
        </div>
      </div>
    </Dialog>
  )
}
