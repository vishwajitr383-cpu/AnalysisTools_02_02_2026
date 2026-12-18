abstract final class ApiEndpoints {
  static const health = '/health';
  static const register = '/auth/register';
  static const registerRecruiter = '/auth/register/recruiter';
  static const login = '/auth/login';
  static const refresh = '/auth/refresh';
  static const logout = '/auth/logout';
  static const currentUser = '/auth/me';
  static const profile = '/profile';
  static const jobs = '/jobs';
  static String job(String id) => '/jobs/$id';
  static String apply(String id) => '/jobs/$id/apply';
  static String saveJob(String id) => '/jobs/$id/save';
  static const appliedJobs = '/jobs/applied';
  static const savedJobs = '/jobs/saved';
  static const resumes = '/resumes';
  static const uploadResume = '/resumes/upload';
  static String resume(String id) => '/resumes/$id';
  static String resumeDefault(String id) => '/resumes/$id/default';
  static String analyzeResume(String id) => '/resumes/$id/analyze';
  static const dashboardStats = '/dashboard/stats';
}
