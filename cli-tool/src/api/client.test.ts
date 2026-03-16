import { LogApiClient } from './client';
import axios, { AxiosInstance } from 'axios';
import MockAdapter from 'axios-mock-adapter';
import { LogEntry, PageResponse, ApiResponse } from '../types';

describe('LogApiClient', () => {
  let client: LogApiClient;
  let mockAxios: MockAdapter;
  const baseUrl = 'http://localhost:8080/api/v1';

  beforeEach(() => {
    client = new LogApiClient(baseUrl);
    // Create a mock adapter for the axios instance inside the client
    const axiosInstance = (client as any).client as AxiosInstance;
    mockAxios = new MockAdapter(axiosInstance);
  });

  afterEach(() => {
    mockAxios.restore();
  });

  describe('queryLogs', () => {
    const mockPageResponse: PageResponse<LogEntry> = {
      content: [
        {
          id: 1,
          serviceName: 'test-service',
          logLevel: 'INFO',
          message: 'Test message',
          timestamp: '2024-01-15T10:30:00.000Z',
          ingestedAt: '2024-01-15T10:30:01.000Z',
        },
      ],
      page: 0,
      size: 50,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    };

    const mockApiResponse: ApiResponse<PageResponse<LogEntry>> = {
      success: true,
      message: 'Success',
      data: mockPageResponse,
      timestamp: '2024-01-15T10:30:00.000Z',
    };

    it('should query logs with all filters', async () => {
      mockAxios.onGet('/logs').reply(200, mockApiResponse);

      const result = await client.queryLogs({
        serviceName: 'test-service',
        level: 'INFO',
        startTime: '2024-01-01T00:00:00',
        endTime: '2024-01-31T23:59:59',
        lastMinutes: 60,
        keyword: 'test',
        page: 0,
        size: 50,
      });

      expect(result.content).toHaveLength(1);
      expect(result.content[0].serviceName).toBe('test-service');
    });

    it('should query logs with no filters', async () => {
      mockAxios.onGet('/logs').reply(200, mockApiResponse);

      const result = await client.queryLogs({});

      expect(result).toBeDefined();
      expect(result.content).toHaveLength(1);
    });

    it('should handle empty results', async () => {
      const emptyResponse: ApiResponse<PageResponse<LogEntry>> = {
        success: true,
        message: 'Success',
        data: {
          content: [],
          page: 0,
          size: 50,
          totalElements: 0,
          totalPages: 0,
          first: true,
          last: true,
        },
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs').reply(200, emptyResponse);

      const result = await client.queryLogs({ serviceName: 'nonexistent' });

      expect(result.content).toHaveLength(0);
      expect(result.totalElements).toBe(0);
    });

    it('should handle network errors', async () => {
      mockAxios.onGet('/logs').networkError();

      await expect(client.queryLogs({})).rejects.toThrow();
    });

    it('should handle 500 errors', async () => {
      mockAxios.onGet('/logs').reply(500, { error: 'Internal Server Error' });

      await expect(client.queryLogs({})).rejects.toThrow();
    });
  });

  describe('getLogsByService', () => {
    it('should get logs by service name', async () => {
      const mockResponse: ApiResponse<PageResponse<LogEntry>> = {
        success: true,
        message: 'Success',
        data: {
          content: [
            {
              id: 1,
              serviceName: 'my-service',
              logLevel: 'INFO',
              message: 'Service log',
              timestamp: '2024-01-15T10:30:00.000Z',
              ingestedAt: '2024-01-15T10:30:01.000Z',
            },
          ],
          page: 0,
          size: 50,
          totalElements: 1,
          totalPages: 1,
          first: true,
          last: true,
        },
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/service/my-service').reply(200, mockResponse);

      const result = await client.getLogsByService('my-service', 0, 50);

      expect(result.content[0].serviceName).toBe('my-service');
    });

    it('should handle special characters in service name', async () => {
      const mockResponse: ApiResponse<PageResponse<LogEntry>> = {
        success: true,
        message: 'Success',
        data: {
          content: [],
          page: 0,
          size: 50,
          totalElements: 0,
          totalPages: 0,
          first: true,
          last: true,
        },
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/service/service%20with%20spaces').reply(200, mockResponse);

      await client.getLogsByService('service with spaces', 0, 50);

      // Verify the URL was encoded correctly
      expect(mockAxios.history.get[0].url).toContain('service%20with%20spaces');
    });
  });

  describe('getLogsByLevel', () => {
    it('should get logs by level', async () => {
      const mockResponse: ApiResponse<PageResponse<LogEntry>> = {
        success: true,
        message: 'Success',
        data: {
          content: [
            {
              id: 1,
              serviceName: 'test-service',
              logLevel: 'ERROR',
              message: 'Error message',
              timestamp: '2024-01-15T10:30:00.000Z',
              ingestedAt: '2024-01-15T10:30:01.000Z',
            },
          ],
          page: 0,
          size: 50,
          totalElements: 1,
          totalPages: 1,
          first: true,
          last: true,
        },
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/level/ERROR').reply(200, mockResponse);

      const result = await client.getLogsByLevel('ERROR', 0, 50);

      expect(result.content[0].logLevel).toBe('ERROR');
    });
  });

  describe('getRecentLogs', () => {
    it('should get recent logs with default minutes', async () => {
      const mockResponse: ApiResponse<LogEntry[]> = {
        success: true,
        message: 'Success',
        data: [
          {
            id: 1,
            serviceName: 'test-service',
            logLevel: 'INFO',
            message: 'Recent log',
            timestamp: '2024-01-15T10:30:00.000Z',
            ingestedAt: '2024-01-15T10:30:01.000Z',
          },
        ],
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/recent').reply(200, mockResponse);

      const result = await client.getRecentLogs(60);

      expect(result).toHaveLength(1);
      expect(mockAxios.history.get[0].params).toEqual({ minutes: 60 });
    });

    it('should get recent logs with custom minutes', async () => {
      const mockResponse: ApiResponse<LogEntry[]> = {
        success: true,
        message: 'Success',
        data: [],
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/recent').reply(200, mockResponse);

      await client.getRecentLogs(30);

      expect(mockAxios.history.get[0].params).toEqual({ minutes: 30 });
    });
  });

  describe('getServiceNames', () => {
    it('should get list of service names', async () => {
      const mockResponse: ApiResponse<string[]> = {
        success: true,
        message: 'Success',
        data: ['service-1', 'service-2', 'service-3'],
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/services').reply(200, mockResponse);

      const result = await client.getServiceNames();

      expect(result).toHaveLength(3);
      expect(result).toContain('service-1');
    });

    it('should handle empty service list', async () => {
      const mockResponse: ApiResponse<string[]> = {
        success: true,
        message: 'Success',
        data: [],
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/services').reply(200, mockResponse);

      const result = await client.getServiceNames();

      expect(result).toHaveLength(0);
    });
  });

  describe('getLogCount', () => {
    it('should get total log count', async () => {
      const mockResponse: ApiResponse<number> = {
        success: true,
        message: 'Total log count',
        data: 1000,
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/count').reply(200, mockResponse);

      const result = await client.getLogCount();

      expect(result).toBe(1000);
    });

    it('should handle zero count', async () => {
      const mockResponse: ApiResponse<number> = {
        success: true,
        message: 'Total log count',
        data: 0,
        timestamp: '2024-01-15T10:30:00.000Z',
      };
      mockAxios.onGet('/logs/count').reply(200, mockResponse);

      const result = await client.getLogCount();

      expect(result).toBe(0);
    });
  });

  describe('ingestLog', () => {
    it('should ingest a single log', async () => {
      mockAxios.onPost('/logs').reply(201, {
        success: true,
        message: 'Log ingested successfully',
        data: { id: 1 },
      });

      await client.ingestLog({
        serviceName: 'test-service',
        logLevel: 'INFO',
        message: 'Test message',
      });

      expect(mockAxios.history.post).toHaveLength(1);
      expect(JSON.parse(mockAxios.history.post[0].data)).toMatchObject({
        serviceName: 'test-service',
        logLevel: 'INFO',
        message: 'Test message',
      });
    });

    it('should handle ingestion errors', async () => {
      mockAxios.onPost('/logs').reply(400, {
        success: false,
        message: 'Validation failed',
      });

      await expect(
        client.ingestLog({
          serviceName: 'test-service',
          logLevel: 'INFO',
          message: 'Test message',
        })
      ).rejects.toThrow();
    });
  });
});
