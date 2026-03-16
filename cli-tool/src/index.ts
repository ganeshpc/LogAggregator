#!/usr/bin/env node

import { Command } from 'commander';
import chalk from 'chalk';
import { table } from 'table';
import { LogApiClient } from './api/client';
import { LogEntry, CliConfig } from './types';
import { formatTimestamp } from './utils/formatter';

const program = new Command();

const defaultConfig: CliConfig = {
  baseUrl: process.env.LOG_AGGREGATOR_URL || 'http://localhost:8080/api/v1',
  outputFormat: (process.env.LOG_CLI_FORMAT as CliConfig['outputFormat']) || 'table',
};

function getClient(config: Partial<CliConfig> = {}): LogApiClient {
  const baseUrl = config.baseUrl || defaultConfig.baseUrl;
  return new LogApiClient(baseUrl);
}

function output(data: unknown, format: CliConfig['outputFormat'] = defaultConfig.outputFormat): void {
  switch (format) {
    case 'json':
      console.log(JSON.stringify(data, null, 2));
      break;
    case 'pretty':
      console.log(JSON.stringify(data, null, 2));
      break;
    default:
      if (Array.isArray(data) && data.length > 0 && 'serviceName' in data[0]) {
        const logs = data as LogEntry[];
        const tableData = [
          ['ID', 'Service', 'Level', 'Timestamp', 'Message'],
          ...logs.map(log => [
            String(log.id),
            log.serviceName,
            colorizeLevel(log.logLevel),
            formatTimestamp(log.timestamp),
            truncate(log.message, 60),
          ]),
        ];
        console.log(table(tableData));
      } else {
        console.log(JSON.stringify(data, null, 2));
      }
  }
}

function colorizeLevel(level: string): string {
  switch (level) {
    case 'ERROR':
    case 'FATAL':
      return chalk.red(level);
    case 'WARN':
      return chalk.yellow(level);
    case 'INFO':
      return chalk.green(level);
    case 'DEBUG':
      return chalk.blue(level);
    case 'TRACE':
      return chalk.gray(level);
    default:
      return level;
  }
}

function truncate(str: string, maxLen: number): string {
  if (str.length <= maxLen) return str;
  return str.substring(0, maxLen - 3) + '...';
}

program
  .name('log-cli')
  .description('CLI tool for interacting with the Log Aggregation Service')
  .version('1.0.0')
  .option('-u, --url <url>', 'Log aggregation service base URL', defaultConfig.baseUrl);

program
  .command('query')
  .description('Query logs with filters')
  .option('-s, --service <name>', 'Filter by service name')
  .option('-l, --level <level>', 'Filter by log level (TRACE, DEBUG, INFO, WARN, ERROR, FATAL)')
  .option('--start <datetime>', 'Start time (ISO 8601 format)')
  .option('--end <datetime>', 'End time (ISO 8601 format)')
  .option('-m, --minutes <n>', 'Logs from last N minutes', parseInt)
  .option('-k, --keyword <text>', 'Search keyword in message')
  .option('-p, --page <n>', 'Page number', parseInt, 0)
  .option('--size <n>', 'Page size', parseInt, 50)
  .option('-f, --format <format>', 'Output format (table, json, pretty)')
  .action(async (options) => {
    try {
      const client = getClient({ baseUrl: program.opts().url });
      const result = await client.queryLogs({
        serviceName: options.service,
        level: options.level,
        startTime: options.start,
        endTime: options.end,
        lastMinutes: options.minutes,
        keyword: options.keyword,
        page: options.page,
        size: options.size,
      });

      if (options.format === 'json' || options.format === 'pretty') {
        output(result, options.format);
      } else {
        console.log(chalk.bold(`\nLogs (Page ${result.page + 1}/${result.totalPages}, Total: ${result.totalElements})\n`));
        if (result.content.length === 0) {
          console.log(chalk.yellow('No logs found matching criteria.'));
        } else {
          output(result.content, options.format);
        }
      }
    } catch (error) {
      console.error(chalk.red('Error querying logs:'), error instanceof Error ? error.message : error);
      process.exit(1);
    }
  });

program
  .command('service <name>')
  .description('Get logs for a specific service')
  .option('-p, --page <n>', 'Page number', parseInt, 0)
  .option('--size <n>', 'Page size', parseInt, 50)
  .action(async (name, options) => {
    try {
      const client = getClient({ baseUrl: program.opts().url });
      const result = await client.getLogsByService(name, options.page, options.size);
      console.log(chalk.bold(`\nLogs for service: ${name} (Page ${result.page + 1}/${result.totalPages})\n`));
      if (result.content.length === 0) {
        console.log(chalk.yellow('No logs found for this service.'));
      } else {
        output(result.content);
      }
    } catch (error) {
      console.error(chalk.red('Error:'), error instanceof Error ? error.message : error);
      process.exit(1);
    }
  });

program
  .command('level <level>')
  .description('Get logs by level')
  .option('-p, --page <n>', 'Page number', parseInt, 0)
  .option('--size <n>', 'Page size', parseInt, 50)
  .action(async (level, options) => {
    try {
      const client = getClient({ baseUrl: program.opts().url });
      const result = await client.getLogsByLevel(level, options.page, options.size);
      console.log(chalk.bold(`\n${colorizeLevel(level)} logs (Page ${result.page + 1}/${result.totalPages})\n`));
      if (result.content.length === 0) {
        console.log(chalk.yellow('No logs found for this level.'));
      } else {
        output(result.content);
      }
    } catch (error) {
      console.error(chalk.red('Error:'), error instanceof Error ? error.message : error);
      process.exit(1);
    }
  });

program
  .command('recent [minutes]')
  .description('Get recent logs (default: last 60 minutes)')
  .action(async (minutes = 60) => {
    try {
      const client = getClient({ baseUrl: program.opts().url });
      const logs = await client.getRecentLogs(parseInt(minutes, 10));
      console.log(chalk.bold(`\nRecent logs (last ${minutes} minutes): ${logs.length} entries\n`));
      if (logs.length === 0) {
        console.log(chalk.yellow('No recent logs found.'));
      } else {
        output(logs);
      }
    } catch (error) {
      console.error(chalk.red('Error:'), error instanceof Error ? error.message : error);
      process.exit(1);
    }
  });

program
  .command('services')
  .description('List all registered services')
  .action(async () => {
    try {
      const client = getClient({ baseUrl: program.opts().url });
      const services = await client.getServiceNames();
      console.log(chalk.bold('\nRegistered Services:\n'));
      if (services.length === 0) {
        console.log(chalk.yellow('No services registered yet.'));
      } else {
        services.forEach((s, i) => console.log(`  ${i + 1}. ${chalk.cyan(s)}`));
      }
    } catch (error) {
      console.error(chalk.red('Error:'), error instanceof Error ? error.message : error);
      process.exit(1);
    }
  });

program
  .command('count')
  .description('Get total log count')
  .action(async () => {
    try {
      const client = getClient({ baseUrl: program.opts().url });
      const count = await client.getLogCount();
      console.log(chalk.bold(`\nTotal logs: ${chalk.green(count.toLocaleString())}\n`));
    } catch (error) {
      console.error(chalk.red('Error:'), error instanceof Error ? error.message : error);
      process.exit(1);
    }
  });

program.parse();
