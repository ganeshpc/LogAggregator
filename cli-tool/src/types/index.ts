export interface LogEntry {
  id: number;
  serviceName: string;
  logLevel: 'TRACE' | 'DEBUG' | 'INFO' | 'WARN' | 'ERROR' | 'FATAL';
  message: string;
  timestamp: string;
  sourceFile?: string;
  lineNumber?: number;
  threadName?: string;
  ingestedAt: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface LogQueryOptions {
  serviceName?: string;
  level?: string;
  startTime?: string;
  endTime?: string;
  lastMinutes?: number;
  keyword?: string;
  page?: number;
  size?: number;
}

export interface CliConfig {
  baseUrl: string;
  outputFormat: 'table' | 'json' | 'pretty';
}
