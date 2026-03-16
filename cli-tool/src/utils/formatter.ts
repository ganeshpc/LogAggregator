export function formatTimestamp(isoString: string): string {
  const date = new Date(isoString);
  return date.toISOString().replace('T', ' ').substring(0, 19);
}

export function formatLogEntry(entry: {
  id: number;
  serviceName: string;
  logLevel: string;
  message: string;
  timestamp: string;
}): string {
  return `[${formatTimestamp(entry.timestamp)}] [${entry.serviceName}] [${entry.logLevel}] ${entry.message}`;
}
