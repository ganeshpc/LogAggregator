import axios, { AxiosInstance, AxiosError } from 'axios';
import { ApiResponse, LogEntry, PageResponse, LogQueryOptions } from '../types';

export class LogApiClient {
  private client: AxiosInstance;

  constructor(baseUrl: string) {
    this.client = axios.create({
      baseURL: baseUrl,
      timeout: 30000,
      headers: {
        'Content-Type': 'application/json',
      },
    });
  }

  async queryLogs(options: LogQueryOptions): Promise<PageResponse<LogEntry>> {
    const params: Record<string, unknown> = {};
    
    if (options.serviceName) params.serviceName = options.serviceName;
    if (options.level) params.level = options.level;
    if (options.startTime) params.startTime = options.startTime;
    if (options.endTime) params.endTime = options.endTime;
    if (options.lastMinutes) params.lastMinutes = options.lastMinutes;
    if (options.keyword) params.keyword = options.keyword;
    if (options.page !== undefined) params.page = options.page;
    if (options.size !== undefined) params.size = options.size;

    const response = await this.client.get<ApiResponse<PageResponse<LogEntry>>>('/logs', { params });
    return response.data.data;
  }

  async getLogsByService(serviceName: string, page = 0, size = 50): Promise<PageResponse<LogEntry>> {
    const response = await this.client.get<ApiResponse<PageResponse<LogEntry>>>(
      `/logs/service/${encodeURIComponent(serviceName)}`,
      { params: { page, size } }
    );
    return response.data.data;
  }

  async getLogsByLevel(level: string, page = 0, size = 50): Promise<PageResponse<LogEntry>> {
    const response = await this.client.get<ApiResponse<PageResponse<LogEntry>>>(
      `/logs/level/${level}`,
      { params: { page, size } }
    );
    return response.data.data;
  }

  async getRecentLogs(minutes = 60): Promise<LogEntry[]> {
    const response = await this.client.get<ApiResponse<LogEntry[]>>('/logs/recent', {
      params: { minutes },
    });
    return response.data.data;
  }

  async getServiceNames(): Promise<string[]> {
    const response = await this.client.get<ApiResponse<string[]>>('/logs/services');
    return response.data.data;
  }

  async getLogCount(): Promise<number> {
    const response = await this.client.get<ApiResponse<number>>('/logs/count');
    return response.data.data;
  }

  async ingestLog(logEntry: Partial<LogEntry>): Promise<void> {
    await this.client.post('/logs', logEntry);
  }
}
