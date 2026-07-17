export interface HealthResponse {
  data: {
    status: string;
    version: string;
    time: string;
  };
  request_id: string;
}

export async function getHealth(): Promise<HealthResponse> {
  const response = await fetch('/api/v1/health');
  if (!response.ok) {
    throw new Error('Failed to load backend health');
  }
  return response.json();
}
