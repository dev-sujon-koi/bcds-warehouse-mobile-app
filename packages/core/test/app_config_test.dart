import 'package:bcds_core/bcds_core.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  const valid = AppConfig(
    environment: AppEnvironment.prod,
    apiBaseUrl: 'https://api.example.com/prod',
    cognitoRegion: 'ap-southeast-2',
    cognitoUserPoolId: 'ap-southeast-2_abc',
    cognitoClientId: 'client',
    scannerOverride: ScannerOverride.auto,
    sessionTimeout: Duration(minutes: 15),
  );

  test('defaults without --dart-define run in dev with no backend', () {
    final config = AppConfig.fromEnvironment();
    expect(config.environment, AppEnvironment.dev);
    expect(config.isBackendConfigured, isFalse);
    expect(config.sessionTimeout, const Duration(minutes: 15));
    expect(config.validate(), isEmpty);
  });

  test('a complete production config is valid', () {
    expect(valid.isBackendConfigured, isTrue);
    expect(valid.validate(), isEmpty);
  });

  test('rejects plain HTTP', () {
    final config = valid.copyWith(apiBaseUrl: 'http://api.example.com');
    expect(config.validate(), contains('API_BASE_URL must use HTTPS.'));
  });

  test('production requires a backend', () {
    final config = valid.copyWith(apiBaseUrl: '');
    expect(config.validate(), hasLength(1));
  });
}
