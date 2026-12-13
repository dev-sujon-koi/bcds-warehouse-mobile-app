import 'package:flutter/material.dart';

import '../domain/variance_status.dart';
import '../theme/app_theme.dart';

/// Shows a variance status with colour, icon and text together, so the
/// status is readable without relying on colour.
class VarianceBadge extends StatelessWidget {
  const VarianceBadge({required this.status, this.compact = false, super.key});

  final VarianceStatus status;

  /// When true, shows only the icon (the semantics label still has the text).
  final bool compact;

  @override
  Widget build(BuildContext context) {
    final colors = StatusColors.of(context);
    final color = colors.forStatus(status);
    return Semantics(
      label: 'Status: ${status.label}',
      excludeSemantics: true,
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(colors.iconFor(status), color: color, size: 24),
          if (!compact) ...[
            const SizedBox(width: 4),
            Text(
              status.label,
              style: TextStyle(color: color, fontWeight: FontWeight.w600),
            ),
          ],
        ],
      ),
    );
  }
}
