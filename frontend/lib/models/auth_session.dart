class AuthSession {
  const AuthSession({
    required this.id,
    required this.fullName,
    required this.email,
    required this.role,
    required this.verified,
  });

  final String id;
  final String fullName;
  final String email;
  final String role;
  final bool verified;

  factory AuthSession.fromJson(Map<String, dynamic> json) => AuthSession(
    id: json['id']?.toString() ?? '',
    fullName: json['fullName']?.toString() ?? '',
    email: json['email']?.toString() ?? '',
    role: json['role']?.toString() ?? 'CANDIDATE',
    verified: json['verified'] == true,
  );
}
