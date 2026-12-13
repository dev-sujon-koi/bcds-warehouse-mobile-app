import 'package:bcds_core/bcds_core.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

void main() {
  runApp(const ProviderScope(child: AdminApp()));
}

final _router = GoRouter(
  routes: [
    GoRoute(path: '/', builder: (context, state) => const AdminLandingPage()),
  ],
);

/// Root of the admin web portal. User management, reports and analytics
/// are added in milestone M7.
class AdminApp extends StatelessWidget {
  const AdminApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      title: 'BCDS WMS Admin',
      debugShowCheckedModeBanner: false,
      theme: BcdsTheme.light(),
      highContrastTheme: BcdsTheme.light(highContrast: true),
      routerConfig: _router,
    );
  }
}

class AdminLandingPage extends StatelessWidget {
  const AdminLandingPage({super.key});

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(title: const Text('BCDS WMS Admin')),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 480),
          child: Padding(
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(
                  Icons.admin_panel_settings,
                  size: 64,
                  color: Theme.of(context).colorScheme.primary,
                ),
                const SizedBox(height: 16),
                Text('Admin portal', style: textTheme.headlineSmall),
                const SizedBox(height: 8),
                const Text(
                  'Sign in with an Admin account to manage users, '
                  'reports and analytics.',
                  textAlign: TextAlign.center,
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
