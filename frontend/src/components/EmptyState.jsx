import { FolderKanban } from 'lucide-react';

export default function EmptyState({ title = 'Nothing here yet', description = 'When there is something to show, it will appear here.' }) {
  return (
    <div className="empty-state">
      <span className="empty-icon"><FolderKanban size={22} /></span>
      <h3>{title}</h3>
      <p>{description}</p>
    </div>
  );
}
