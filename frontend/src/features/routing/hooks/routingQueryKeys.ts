export const routingQueryKeys = {
  all: ['routing'] as const,
  vehicleProfiles: () => [...routingQueryKeys.all, 'vehicle-profiles'] as const,
};
