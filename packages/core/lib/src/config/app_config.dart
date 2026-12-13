import 'package:meta/meta.dart';

/// Deployment environment the build targets.
enum AppEnvironment { dev, staging, prod }

/// Which scanner implementation to use. `auto` detects the device at startup.
enum ScannerOverride { auto, zebra, camera, mock }

/// Runtime configuration, supplied at build time with `--dart-define`
/// (or `--dart-define-from-file=env/dev.json`). Nothing secret lives here:
/// Cognito pool and client IDs are public identifiers.
@immutable
class AppConfig {
  const AppConfig({
    required this.environment,
    required this.apiBaseUrl,
    required this.cognitoRegion,
    required this.cognitoUserPoolId,
    required this.cognitoClientId,
    required this.scannerOverride,
    required this.sessionTimeout,
  });

  /// Reads every value from compile-time `--dart-define` constants.
  factory AppConfig.fromEnvironment() {
    return AppConfig(
      environment: _parseEnum(
        AppEnvironment.values,
        const String.fromEnvironment('APP_ENV', defaultValue: 'dev'),
        AppEnvironment.dev,
      ),
      apiBaseUrl: const String.fromEnvironment('API_BASE_URL'),
      cognitoRegion: const String.fromEnvironment(
        'COGNITO_REGION',
        defaultValue: 'ap-southeast-2',
      ),
      cognitoUserPoolId: const String.fromEnvironment('COGNITO_USER_POOL_ID'),
      cognitoClientId: const String.fromEnvironment('COGNITO_CLIENT_ID'),
      scannerOverride: _parseEnum(
        ScannerOverride.values,
        const String.fromEnvironment('SCANNER', defaultValue: 'auto'),
        ScannerOverride.auto,
      ),
      sessionTimeout: const Duration(
        minutes: int.fromEnvironment(
          'SESSION_TIMEOUT_MINUTES',
          defaultValue: 15,
        ),
      ),
    );
  }

  final AppEnvironment environment;

  /// REST API root, for example `https://abc123.execute-api.ap-southeast-2.amazonaws.com/prod`.
  /// Empty means no backend is configured; the app then runs against local
  /// demo data.
  final String apiBaseUrl;
  final String cognitoRegion;
  final String cognitoUserPoolId;
  final String cognitoClientId;
  final ScannerOverride scannerOverride;

  /// Idle time before the user must log in again.
  final Duration sessionTimeout;

  bool get isBackendConfigured =>
      apiBaseUrl.isNotEmpty &&
      cognitoUserPoolId.isNotEmpty &&
      cognitoClientId.isNotEmpty;

  /// Returns a list of problems; empty when the config is usable.
  List<String> validate() {
    final problems = <String>[];
    if (apiBaseUrl.isNotEmpty && !apiBaseUrl.startsWith('https://')) {
      problems.add('API_BASE_URL must use HTTPS.');
    }
    if (environment == AppEnvironment.prod && !isBackendConfigured) {
      problems.add(
        'Production builds need API_BASE_URL, COGNITO_USER_POOL_ID and '
        'COGNITO_CLIENT_ID.',
      );
    }
    if (sessionTimeout <= Duration.zero) {
      problems.add('SESSION_TIMEOUT_MINUTES must be positive.');
    }
    return problems;
  }

  AppConfig copyWith({
    AppEnvironment? environment,
    String? apiBaseUrl,
    String? cognitoRegion,
    String? cognitoUserPoolId,
    String? cognitoClientId,
    ScannerOverride? scannerOverride,
    Duration? sessionTimeout,
  }) {
    return AppConfig(
      environment: environment ?? this.environment,
      apiBaseUrl: apiBaseUrl ?? this.apiBaseUrl,
      cognitoRegion: cognitoRegion ?? this.cognitoRegion,
      cognitoUserPoolId: cognitoUserPoolId ?? this.cognitoUserPoolId,
      cognitoClientId: cognitoClientId ?? this.cognitoClientId,
      scannerOverride: scannerOverride ?? this.scannerOverride,
      sessionTimeout: sessionTimeout ?? this.sessionTimeout,
    );
  }

  static T _parseEnum<T extends Enum>(List<T> values, String raw, T fallback) {
    for (final value in values) {
      if (value.name == raw.trim().toLowerCase()) return value;
    }
    return fallback;
  }
}
