import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../core/api_endpoints.dart';
import '../../repositories/auth_repository.dart';

class JobsScreen extends StatefulWidget {
  const JobsScreen({required this.api, super.key});

  final ApiClient api;

  @override
  State<JobsScreen> createState() => _JobsScreenState();
}

class _JobsScreenState extends State<JobsScreen> {
  final _query = TextEditingController();
  List<Map<String, dynamic>> _jobs = [];
  String? _error;
  bool _loading = false;

  @override
  void initState() {
    super.initState();
    _search();
  }

  @override
  void dispose() {
    _query.dispose();
    super.dispose();
  }

  Future<void> _search() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final response = await widget.api.get(
        ApiEndpoints.jobs,
        queryParameters: {'q': _query.text.trim()},
      );
      final values = response is List
          ? response
          : response is Map<String, dynamic>
          ? response['items'] ?? response['jobs'] ?? response['data']
          : null;
      if (values is! List) {
        throw const FormatException('Unexpected jobs response.');
      }
      _jobs = values.whereType<Map<String, dynamic>>().toList();
    } catch (error) {
      _error = apiErrorMessage(error);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _jobAction(String id, {required bool apply}) async {
    try {
      await widget.api.post(
        apply ? ApiEndpoints.apply(id) : ApiEndpoints.saveJob(id),
      );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(apply ? 'Application submitted.' : 'Job saved.'),
        ),
      );
      await _search();
    } catch (error) {
      if (!mounted) return;
      ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text(apiErrorMessage(error))));
    }
  }

  @override
  Widget build(BuildContext context) => Column(
    children: [
      Padding(
        padding: const EdgeInsets.fromLTRB(20, 20, 20, 12),
        child: Row(
          children: [
            Expanded(
              child: TextField(
                controller: _query,
                textInputAction: TextInputAction.search,
                onSubmitted: (_) => _search(),
                decoration: const InputDecoration(
                  labelText: 'Search jobs by title, company, or skills',
                  prefixIcon: Icon(Icons.search),
                ),
              ),
            ),
            const SizedBox(width: 8),
            FilledButton(onPressed: _search, child: const Text('Search')),
          ],
        ),
      ),
      if (_loading) const LinearProgressIndicator(),
      if (_error != null)
        Padding(
          padding: const EdgeInsets.all(16),
          child: Card(
            color: Theme.of(context).colorScheme.errorContainer,
            child: ListTile(
              title: Text(_error!),
              trailing: IconButton(
                tooltip: 'Retry',
                onPressed: _search,
                icon: const Icon(Icons.refresh),
              ),
            ),
          ),
        ),
      Expanded(
        child: _jobs.isEmpty && !_loading
            ? const Center(child: Text('No jobs found. Try another search.'))
            : ListView.separated(
                padding: const EdgeInsets.all(20),
                itemCount: _jobs.length,
                separatorBuilder: (_, _) => const SizedBox(height: 10),
                itemBuilder: (context, index) {
                  final job = _jobs[index];
                  final id = job['id']?.toString() ?? '';
                  final saved = job['isSaved'] == true;
                  return Card(
                    child: Padding(
                      padding: const EdgeInsets.all(16),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            job['title']?.toString() ?? 'Untitled job',
                            style: Theme.of(context).textTheme.titleLarge,
                          ),
                          const SizedBox(height: 4),
                          Text(
                            '${job['companyName'] ?? job['company'] ?? 'Company'}'
                            ' • ${job['location'] ?? 'Location not specified'}',
                          ),
                          if ((job['description'] ?? job['responsibilities'])
                                  ?.toString()
                                  .isNotEmpty ==
                              true) ...[
                            const SizedBox(height: 8),
                            Text(
                              (job['description'] ?? job['responsibilities'])
                                  .toString(),
                              maxLines: 3,
                              overflow: TextOverflow.ellipsis,
                            ),
                          ],
                          const SizedBox(height: 12),
                          Wrap(
                            spacing: 8,
                            children: [
                              OutlinedButton.icon(
                                onPressed: id.isEmpty
                                    ? null
                                    : () => _jobAction(id, apply: false),
                                icon: Icon(
                                  saved
                                      ? Icons.bookmark
                                      : Icons.bookmark_add_outlined,
                                ),
                                label: Text(saved ? 'Saved' : 'Save'),
                              ),
                              FilledButton.icon(
                                onPressed: id.isEmpty
                                    ? null
                                    : () => _jobAction(id, apply: true),
                                icon: const Icon(Icons.send_outlined),
                                label: const Text('Apply'),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  );
                },
              ),
      ),
    ],
  );
}
