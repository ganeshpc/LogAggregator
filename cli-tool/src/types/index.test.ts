import { LogEntry, PageResponse, ApiResponse, LogQueryOptions, CliConfig } from './index';

describe('Type definitions', () => {
  describe('LogEntry', () => {
    it('should accept valid log entry', () => {
      const entry: LogEntry = {
        id: 1,
        serviceName: 'test-service',
        logLevel: 'INFO',
        message: 'Test message',
        timestamp: '2024-01-15T10:30:00.000Z',
        ingestedAt: '2024-01-15T10:30:01.000Z',
      };

      expect(entry.id).toBe(1);
      expect(entry.serviceName).toBe('test-service');
      expect(entry.logLevel).toBe('INFO');
    });

    it('should accept all log levels', () => {
      const levels: LogEntry['logLevel'][] = ['TRACE', 'DEBUG', 'INFO', 'WARN', 'ERROR', 'FATAL'];
      
      levels.forEach(level => {
        const entry: LogEntry = {
          id: 1,
          serviceName: 'test',
          logLevel: level,
          message: 'Test',
          timestamp: '2024-01-15T10:30:00.000Z',
          ingestedAt: '2024-01-15T10:30:01.000Z',
        };
        expect(entry.logLevel).toBe(level);
      });
    });

    it('should accept optional fields', () => {
      const entry: LogEntry = {
        id: 1,
        serviceName: 'test-service',
        logLevel: 'ERROR',
        message: 'Error occurred',
        timestamp: '2024-01-15T10:30:00.000Z',
        ingestedAt: '2024-01-15T10:30:01.000Z',
        sourceFile: 'ErrorHandler.java',
        lineNumber: 42,
        threadName: 'worker-1',
      };

      expect(entry.sourceFile).toBe('ErrorHandler.java');
      expect(entry.lineNumber).toBe(42);
      expect(entry.threadName).toBe('worker-1');
    });
  });

  describe('PageResponse', () => {
    it('should accept valid page response', () => {
      const page: PageResponse<LogEntry> = {
        content: [
          {
            id: 1,
            serviceName: 'test',
            logLevel: 'INFO',
            message: 'Test',
            timestamp: '2024-01-15T10:30:00.000Z',
            ingestedAt: '2024-01-15T10:30:01.000Z',
          },
        ],
        page: 0,
        size: 50,
        totalElements: 100,
        totalPages: 2,
        first: true,
        last: false,
      };

      expect(page.content).toHaveLength(1);
      expect(page.page).toBe(0);
      expect(page.totalPages).toBe(2);
      expect(page.first).toBe(true);
      expect(page.last).toBe(false);
    });

    it('should work with empty content', () => {
      const page: PageResponse<LogEntry> = {
        content: [],
        page: 0,
        size: 50,
        totalElements: 0,
        totalPages: 0,
        first: true,
        last: true,
      };

      expect(page.content).toHaveLength(0);
      expect(page.first).toBe(true);
      expect(page.last).toBe(true);
    });

    it('should work with different types', () => {
      const stringPage: PageResponse<string> = {
        content: ['item1', 'item2'],
        page: 0,
        size: 10,
        totalElements: 2,
        totalPages: 1,
        first: true,
        last: true,
      };

      expect(stringPage.content).toContain('item1');
    });
  });

  describe('ApiResponse', () => {
    it('should accept valid API response', () => {
      const response: ApiResponse<LogEntry[]> = {
        success: true,
        message: 'Success',
        data: [
          {
            id: 1,
            serviceName: 'test',
            logLevel: 'INFO',
            message: 'Test',
            timestamp: '2024-01-15T10:30:00.000Z',
            ingestedAt: '2024-01-15T10:30:01.000Z',
          },
        ],
        timestamp: '2024-01-15T10:30:00.000Z',
      };

      expect(response.success).toBe(true);
      expect(response.data).toHaveLength(1);
    });

    it('should accept error response', () => {
      const response: ApiResponse<null> = {
        success: false,
        message: 'Validation failed',
        data: null,
        timestamp: '2024-01-15T10:30:00.000Z',
      };

      expect(response.success).toBe(false);
      expect(response.data).toBeNull();
    });
  });

  describe('LogQueryOptions', () => {
    it('should accept empty options', () => {
      const options: LogQueryOptions = {};
      expect(Object.keys(options)).toHaveLength(0);
    });

    it('should accept all query options', () => {
      const options: LogQueryOptions = {
        serviceName: 'test-service',
        level: 'ERROR',
        startTime: '2024-01-01T00:00:00',
        endTime: '2024-01-31T23:59:59',
        lastMinutes: 60,
        keyword: 'error',
        page: 0,
        size: 50,
      };

      expect(options.serviceName).toBe('test-service');
      expect(options.level).toBe('ERROR');
      expect(options.lastMinutes).toBe(60);
      expect(options.page).toBe(0);
      expect(options.size).toBe(50);
    });

    it('should accept partial options', () => {
      const options: LogQueryOptions = {
        serviceName: 'test-service',
        page: 1,
      };

      expect(options.serviceName).toBe('test-service');
      expect(options.page).toBe(1);
      expect(options.level).toBeUndefined();
    });
  });

  describe('CliConfig', () => {
    it('should accept valid config', () => {
      const config: CliConfig = {
        baseUrl: 'http://localhost:8080/api/v1',
        outputFormat: 'table',
      };

      expect(config.baseUrl).toBe('http://localhost:8080/api/v1');
      expect(config.outputFormat).toBe('table');
    });

    it('should accept all output formats', () => {
      const formats: CliConfig['outputFormat'][] = ['table', 'json', 'pretty'];
      
      formats.forEach(format => {
        const config: CliConfig = {
          baseUrl: 'http://localhost:8080/api/v1',
          outputFormat: format,
        };
        expect(config.outputFormat).toBe(format);
      });
    });
  });
});
