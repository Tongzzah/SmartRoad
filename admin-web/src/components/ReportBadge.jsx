function ReportBadge({ type, status }) {
  if (status) {
    const statusClass = `badge badge-status-${status.replace('_', '-')}`;
    return <span className={statusClass}>{status.replace('_', ' ')}</span>;
  }
  
  if (type) {
    return <span className="badge badge-type">{type.replace('_', ' ')}</span>;
  }

  return null;
}

export default ReportBadge;
