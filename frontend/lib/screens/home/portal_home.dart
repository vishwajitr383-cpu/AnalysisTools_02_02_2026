import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../core/api_client.dart';
import '../../models/auth_session.dart';
import '../../repositories/auth_repository.dart';
import 'dashboard_screen.dart';
import 'jobs_screen.dart';
import 'notifications_screen.dart';
import 'profile_screen.dart';
import 'recruiter_jobs_screen.dart';
import 'resumes_screen.dart';
import 'settings_screen.dart';
import 'admin_screen.dart';

class PortalHome extends StatefulWidget {
  const PortalHome({
    required this.session,
    required this.api,
    required this.preferences,
    required this.onLogout,
    super.key,
  });

  final AuthSession session;
  final ApiClient api;
  final SharedPreferences preferences;
  final Future<void> Function() onLogout;

  @override
  State<PortalHome> createState() => _PortalHomeState();
}

class _PortalHomeState extends State<PortalHome> {
  int _selectedIndex = 0;
  late bool _verified = widget.session.verified;

  Future<void> _verifyEmail() async {
    final code = TextEditingController();
    try {
      await widget.api.post(
        '/auth/verification/request',
        data: {'email': widget.session.email},
      );
      if (!mounted) return;
      final confirmed = await showDialog<bool>(
        context: context,
        builder: (context) => AlertDialog(
          title: const Text('Verify your email'),
          content: TextField(
            controller: code,
            keyboardType: TextInputType.number,
            maxLength: 6,
            decoration: const InputDecoration(
              labelText: 'Six-digit verification code',
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context, false),
              child: const Text('Cancel'),
            ),
            FilledButton(
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Verify'),
            ),
          ],
        ),
      );
      if (confirmed != true) return;
      await widget.api.post(
        '/auth/verification/confirm',
        data: {'email': widget.session.email, 'code': code.text.trim()},
      );
      if (mounted) setState(() => _verified = true);
    } catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text(apiErrorMessage(error))));
      }
    } finally {
      code.dispose();
    }
  }

  @override
  Widget build(BuildContext context) {
    final List<Widget> screens;
    final List<(IconData, String)> destinations;
    if (widget.session.role == 'RECRUITER') {
      screens = [
        RecruiterJobsScreen(api: widget.api),
        SettingsScreen(
          api: widget.api,
          preferences: widget.preferences,
          onLogout: widget.onLogout,
        ),
      ];
      destinations = const [
        (Icons.work_outline, 'Manage jobs'),
        (Icons.settings_outlined, 'Settings'),
      ];
    } else if (widget.session.role == 'ADMIN') {
      screens = [
        AdminScreen(api: widget.api, currentUserId: widget.session.id),
        SettingsScreen(
          api: widget.api,
          preferences: widget.preferences,
          onLogout: widget.onLogout,
        ),
      ];
      destinations = const [
        (Icons.admin_panel_settings_outlined, 'Administration'),
        (Icons.settings_outlined, 'Settings'),
      ];
    } else {
      screens = [
        DashboardScreen(api: widget.api, session: widget.session),
        ProfileScreen(api: widget.api),
        JobsScreen(api: widget.api),
        ResumesScreen(api: widget.api),
        NotificationsScreen(api: widget.api),
        SettingsScreen(
          api: widget.api,
          preferences: widget.preferences,
          onLogout: widget.onLogout,
        ),
      ];
      destinations = const [
        (Icons.dashboard_outlined, 'Dashboard'),
        (Icons.person_outline, 'Profile'),
        (Icons.work_outline, 'Jobs'),
        (Icons.description_outlined, 'Resumes'),
        (Icons.notifications_outlined, 'Alerts'),
        (Icons.settings_outlined, 'Settings'),
      ];
    }

    return Scaffold(
      appBar: AppBar(
        title: const Text('CareerPortal'),
        actions: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: Center(
              child: Text(
                widget.session.fullName,
                style: Theme.of(context).textTheme.labelLarge,
              ),
            ),
          ),
        ],
      ),
      body: Column(
        children: [
          if (!_verified &&
              (widget.session.role == 'CANDIDATE' ||
                  widget.session.role == 'RECRUITER'))
            MaterialBanner(
              content: const Text(
                'Verify your email to unlock applications and job publishing.',
              ),
              actions: [
                TextButton(
                  onPressed: _verifyEmail,
                  child: const Text('Verify email'),
                ),
              ],
            ),
          Expanded(
            child: LayoutBuilder(
              builder: (context, constraints) {
                if (constraints.maxWidth >= 760) {
                  return Row(
                    children: [
                      NavigationRail(
                        selectedIndex: _selectedIndex,
                        onDestinationSelected: (index) =>
                            setState(() => _selectedIndex = index),
                        labelType: NavigationRailLabelType.all,
                        destinations: [
                          for (final (icon, label) in destinations)
                            NavigationRailDestination(
                              icon: Icon(icon),
                              label: Text(label),
                            ),
                        ],
                      ),
                      const VerticalDivider(width: 1),
                      Expanded(child: screens[_selectedIndex]),
                    ],
                  );
                }
                return Column(
                  children: [
                    Expanded(child: screens[_selectedIndex]),
                    NavigationBar(
                      selectedIndex: _selectedIndex,
                      onDestinationSelected: (index) =>
                          setState(() => _selectedIndex = index),
                      destinations: [
                        for (final (icon, label) in destinations)
                          NavigationDestination(icon: Icon(icon), label: label),
                      ],
                    ),
                  ],
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}
