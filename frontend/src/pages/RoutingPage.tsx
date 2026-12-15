import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';

import { ROUTE_PATHS } from '@/shared/constants/routes';
import { useMapState } from '@/shared/map';

export function RoutingPage() {
  const navigate = useNavigate();
  const { openRoutingWorkspace } = useMapState();

  useEffect(() => {
    openRoutingWorkspace('point-to-point');
    navigate(ROUTE_PATHS.EXPLORE, { replace: true });
  }, [navigate, openRoutingWorkspace]);

  return null;
}
