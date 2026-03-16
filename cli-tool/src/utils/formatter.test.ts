import { formatTimestamp, formatLogEntry } from './formatter';

describe('formatTimestamp', () => {
  it('should format ISO timestamp to readable format', () => {
    const isoString = '2024-01-15T10:30:45.123Z';
    const result = formatTimestamp(isoString);
    
    expect(result).toBe('2024-01-15 10:30:45');
  });

  it('should handle different ISO formats', () => {
    const isoString = '2024-12-31T23:59:59.999Z';
    const result = formatTimestamp(isoString);
    
    expect(result).toBe('2024-12-31 23:59:59');
  });

  it('should handle timestamps without milliseconds', () => {
    const isoString = '2024-06-15T08:00:00Z';
    const result = formatTimestamp(isoString);
    
    expect(result).toBe('2024-06-15 08:00:00');
  });

  it('should handle epoch timestamps', () => {
    const epochString = '1970-01-01T00:00:00.000Z';
    const result = formatTimestamp(epochString);
    
    expect(result).toBe('1970-01-01 00:00:00');
  });
});

describe('formatLogEntry', () => {
  it('should format log entry with all fields', () => {
    const entry = {
      id: 1,
      serviceName: 'test-service',
      logLevel: 'INFO',
      message: 'This is a test message',
      timestamp: '2024-01-15T10:30:45.123Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('[2024-01-15 10:30:45]');
    expect(result).toContain('[test-service]');
    expect(result).toContain('[INFO]');
    expect(result).toContain('This is a test message');
  });

  it('should format log entry with ERROR level', () => {
    const entry = {
      id: 2,
      serviceName: 'error-service',
      logLevel: 'ERROR',
      message: 'Something went wrong',
      timestamp: '2024-01-15T14:20:00.000Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('[ERROR]');
    expect(result).toContain('error-service');
    expect(result).toContain('Something went wrong');
  });

  it('should format log entry with DEBUG level', () => {
    const entry = {
      id: 3,
      serviceName: 'debug-service',
      logLevel: 'DEBUG',
      message: 'Debug information',
      timestamp: '2024-01-15T09:00:00.000Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('[DEBUG]');
    expect(result).toContain('debug-service');
  });

  it('should handle messages with special characters', () => {
    const entry = {
      id: 4,
      serviceName: 'test-service',
      logLevel: 'WARN',
      message: 'Warning: special chars @#$%^&*()',
      timestamp: '2024-01-15T12:00:00.000Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('Warning: special chars @#$%^&*()');
  });

  it('should handle messages with JSON content', () => {
    const entry = {
      id: 5,
      serviceName: 'api-service',
      logLevel: 'INFO',
      message: '{"status":"ok","id":123}',
      timestamp: '2024-01-15T16:45:30.000Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('{"status":"ok","id":123}');
  });

  it('should handle empty message', () => {
    const entry = {
      id: 6,
      serviceName: 'test-service',
      logLevel: 'INFO',
      message: '',
      timestamp: '2024-01-15T10:00:00.000Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('[test-service]');
    expect(result).toContain('[INFO]');
  });

  it('should handle very long service names', () => {
    const entry = {
      id: 7,
      serviceName: 'very-long-service-name-that-might-cause-formatting-issues',
      logLevel: 'INFO',
      message: 'Test',
      timestamp: '2024-01-15T10:00:00.000Z',
    };

    const result = formatLogEntry(entry);

    expect(result).toContain('very-long-service-name-that-might-cause-formatting-issues');
  });
});
