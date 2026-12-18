import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../core/api_endpoints.dart';
import '../../repositories/auth_repository.dart';

class ProfileScreen extends StatefulWidget {
  const ProfileScreen({required this.api, super.key});

  final ApiClient api;

  @override
  State<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends State<ProfileScreen> {
  final _formKey = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _phone = TextEditingController();
  final _headline = TextEditingController();
  final _city = TextEditingController();
  final _summary = TextEditingController();
  final _expectedMin = TextEditingController();
  final _expectedMax = TextEditingController();
  final _noticePeriod = TextEditingController();
  final _targetRoles = TextEditingController();
  final _preferredCities = TextEditingController();
  Map<String, dynamic>? _profile;
  String _workMode = 'ANY';
  String? _error;
  bool _loading = true;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void dispose() {
    _name.dispose();
    _phone.dispose();
    _headline.dispose();
    _city.dispose();
    _summary.dispose();
    _expectedMin.dispose();
    _expectedMax.dispose();
    _noticePeriod.dispose();
    _targetRoles.dispose();
    _preferredCities.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final response = await widget.api.get(ApiEndpoints.profile);
      if (response is! Map<String, dynamic>) {
        throw const FormatException('Unexpected profile response.');
      }
      _profile = response;
      _name.text = response['fullName']?.toString() ?? '';
      _phone.text = response['phone']?.toString() ?? '';
      _headline.text = response['headline']?.toString() ?? '';
      _city.text = response['city']?.toString() ?? '';
      _summary.text = response['summary']?.toString() ?? '';
      _expectedMin.text = response['expectedMinLpa']?.toString() ?? '';
      _expectedMax.text = response['expectedMaxLpa']?.toString() ?? '';
      _noticePeriod.text = response['noticePeriodDays']?.toString() ?? '';
      _targetRoles.text = _joinValues(response['targetRoles']);
      _preferredCities.text = _joinValues(response['preferredCities']);
      _workMode = response['workMode']?.toString() ?? 'ANY';
    } catch (error) {
      _error = apiErrorMessage(error);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _save() async {
    if (!(_formKey.currentState?.validate() ?? false)) return;
    final previous = _profile;
    if (previous == null) return;
    setState(() {
      _saving = true;
      _error = null;
    });
    try {
      final request = Map<String, dynamic>.from(previous)
        ..remove('id')
        ..remove('completenessPercent')
        ..remove('incompleteSections')
        ..addAll({
          'fullName': _name.text.trim(),
          'phone': _phone.text.trim(),
          'headline': _headline.text.trim(),
          'city': _city.text.trim(),
          'summary': _summary.text.trim(),
          'expectedMinLpa': _parseAmount(_expectedMin.text),
          'expectedMaxLpa': _parseAmount(_expectedMax.text),
          'noticePeriodDays': int.tryParse(_noticePeriod.text.trim()),
          'targetRoles': _splitValues(_targetRoles.text),
          'preferredCities': _splitValues(_preferredCities.text),
          'workMode': _workMode,
        });
      for (final key in ['skills', 'education', 'experiences']) {
        final items = request[key];
        if (items is List) {
          request[key] = items
              .whereType<Map<String, dynamic>>()
              .map((item) => Map<String, dynamic>.from(item)..remove('id'))
              .toList();
        }
      }
      final response = await widget.api.put(
        ApiEndpoints.profile,
        data: request,
      );
      if (response is! Map<String, dynamic>) {
        throw const FormatException('Unexpected profile response.');
      }
      _profile = response;
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(const SnackBar(content: Text('Profile saved.')));
      }
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final profile = _profile;
    return ListView(
      padding: const EdgeInsets.all(24),
      children: [
        Text('Your profile', style: Theme.of(context).textTheme.headlineMedium),
        const SizedBox(height: 16),
        if (_loading) const LinearProgressIndicator(),
        if (_error != null) ...[
          _ErrorCard(message: _error!, onRetry: _load),
          const SizedBox(height: 16),
        ],
        if (profile != null) ...[
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Row(
                children: [
                  const Icon(Icons.track_changes_outlined),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Profile completeness: ${profile['completenessPercent'] ?? 0}%',
                          style: Theme.of(context).textTheme.titleMedium,
                        ),
                        const SizedBox(height: 8),
                        LinearProgressIndicator(
                          value:
                              ((profile['completenessPercent'] as num?)
                                      ?.toDouble() ??
                                  0) /
                              100,
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Form(
                key: _formKey,
                child: Column(
                  children: [
                    TextFormField(
                      controller: _name,
                      decoration: const InputDecoration(labelText: 'Full name'),
                      validator: (value) =>
                          value == null || value.trim().isEmpty
                          ? 'Name is required'
                          : null,
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      initialValue: profile['email']?.toString() ?? '',
                      readOnly: true,
                      decoration: const InputDecoration(labelText: 'Email'),
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _phone,
                      keyboardType: TextInputType.phone,
                      decoration: const InputDecoration(labelText: 'Phone'),
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _headline,
                      decoration: const InputDecoration(labelText: 'Headline'),
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _city,
                      decoration: const InputDecoration(
                        labelText: 'Current city',
                      ),
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _summary,
                      minLines: 3,
                      maxLines: 6,
                      decoration: const InputDecoration(
                        labelText: 'Profile summary',
                        alignLabelWithHint: true,
                      ),
                    ),
                    const SizedBox(height: 12),
                    DropdownButtonFormField<String>(
                      initialValue: _workMode,
                      decoration: const InputDecoration(
                        labelText: 'Preferred work mode',
                      ),
                      items: const [
                        DropdownMenuItem(value: 'ANY', child: Text('Any')),
                        DropdownMenuItem(
                          value: 'ONSITE',
                          child: Text('On-site'),
                        ),
                        DropdownMenuItem(
                          value: 'HYBRID',
                          child: Text('Hybrid'),
                        ),
                        DropdownMenuItem(
                          value: 'REMOTE',
                          child: Text('Remote'),
                        ),
                      ],
                      onChanged: (value) {
                        if (value != null) setState(() => _workMode = value);
                      },
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _targetRoles,
                      decoration: const InputDecoration(
                        labelText: 'Target roles (comma separated)',
                      ),
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _preferredCities,
                      decoration: const InputDecoration(
                        labelText: 'Preferred cities (comma separated)',
                      ),
                    ),
                    const SizedBox(height: 12),
                    Row(
                      children: [
                        Expanded(
                          child: TextFormField(
                            controller: _expectedMin,
                            keyboardType: const TextInputType.numberWithOptions(
                              decimal: true,
                            ),
                            decoration: const InputDecoration(
                              labelText: 'Minimum salary (LPA)',
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: TextFormField(
                            controller: _expectedMax,
                            keyboardType: const TextInputType.numberWithOptions(
                              decimal: true,
                            ),
                            decoration: const InputDecoration(
                              labelText: 'Maximum salary (LPA)',
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: _noticePeriod,
                      keyboardType: TextInputType.number,
                      decoration: const InputDecoration(
                        labelText: 'Notice period (days)',
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Available for work'),
                      value: profile['availableForWork'] == true,
                      onChanged: (value) => setState(
                        () =>
                            _profile = {...profile, 'availableForWork': value},
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Show phone to recruiters'),
                      value: profile['phoneVisible'] == true,
                      onChanged: (value) => setState(
                        () => _profile = {...profile, 'phoneVisible': value},
                      ),
                    ),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Show email to recruiters'),
                      value: profile['emailVisible'] == true,
                      onChanged: (value) => setState(
                        () => _profile = {...profile, 'emailVisible': value},
                      ),
                    ),
                    const SizedBox(height: 16),
                    Align(
                      alignment: Alignment.centerRight,
                      child: FilledButton.icon(
                        onPressed: _saving ? null : _save,
                        icon: const Icon(Icons.save_outlined),
                        label: Text(_saving ? 'Saving…' : 'Save profile'),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
          const SizedBox(height: 16),
          _ListSummary(
            title: 'Skills',
            entries: profile['skills'],
            label: (item) => item['name']?.toString() ?? '',
          ),
          const SizedBox(height: 12),
          _ListSummary(
            title: 'Education',
            entries: profile['education'],
            label: (item) =>
                '${item['degree'] ?? ''} — ${item['university'] ?? ''}',
          ),
          const SizedBox(height: 12),
          _ListSummary(
            title: 'Work experience',
            entries: profile['experiences'],
            label: (item) =>
                '${item['title'] ?? ''} — ${item['company'] ?? ''}',
          ),
        ],
      ],
    );
  }

  String _joinValues(dynamic value) => value is List ? value.join(', ') : '';

  List<String> _splitValues(String value) => value
      .split(',')
      .map((item) => item.trim())
      .where((item) => item.isNotEmpty)
      .toList();

  double? _parseAmount(String value) {
    final trimmed = value.trim();
    return trimmed.isEmpty ? null : double.tryParse(trimmed);
  }
}

class _ErrorCard extends StatelessWidget {
  const _ErrorCard({required this.message, required this.onRetry});

  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) => Card(
    color: Theme.of(context).colorScheme.errorContainer,
    child: ListTile(
      title: Text(message),
      trailing: IconButton(
        tooltip: 'Retry',
        onPressed: onRetry,
        icon: const Icon(Icons.refresh),
      ),
    ),
  );
}

class _ListSummary extends StatelessWidget {
  const _ListSummary({
    required this.title,
    required this.entries,
    required this.label,
  });

  final String title;
  final dynamic entries;
  final String Function(Map<String, dynamic>) label;

  @override
  Widget build(BuildContext context) {
    final values = entries is List
        ? entries.whereType<Map<String, dynamic>>().toList()
        : <Map<String, dynamic>>[];
    return Card(
      child: ExpansionTile(
        title: Text('$title (${values.length})'),
        children: values.isEmpty
            ? [const ListTile(title: Text('No entries yet.'))]
            : [
                for (final item in values)
                  ListTile(
                    dense: true,
                    title: Text(label(item)),
                    subtitle: Text(
                      item['proficiency']?.toString() ??
                          item['fieldOfStudy']?.toString() ??
                          item['employmentType']?.toString() ??
                          '',
                    ),
                  ),
              ],
      ),
    );
  }
}
