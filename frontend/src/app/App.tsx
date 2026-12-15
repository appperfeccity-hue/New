import type { ReactNode } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import type { Role } from '../shared/types/api';
import { AuthProvider, homeFor, useAuth } from './auth/AuthContext';
import { AppShell } from './AppShell';
import { Loading } from '../shared/components/ui';
import { Login } from './Login';
import { SkuEditor } from '../modules/product/sku-editor/SkuEditor';
import { SkuMaster } from '../modules/product/sku-master/SkuMaster';
import { ConsultantCanvas } from '../modules/project/consultant-canvas/ConsultantCanvas';
import { ProjectList } from '../modules/project/project-configuration/ProjectList';
import { ProjectPdf } from '../modules/project/tps/ProjectPdf';
import { PublishedLibrary } from '../modules/project/project-configuration/PublishedLibrary';
import { DesignerCanvas } from '../modules/design/designer-canvas/DesignerCanvas';
import { DesignLibrary } from '../modules/design/design-library/DesignLibrary';

function RequireRole({ role, children }: { role: Role; children: ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <Loading />;
  if (!user) return <Navigate to="/login" replace />;
  if (user.role !== role) return <Navigate to={homeFor(user.role)} replace />;
  return <>{children}</>;
}

function Home() {
  const { user, loading } = useAuth();
  if (loading) return <Loading />;
  return <Navigate to={user ? homeFor(user.role) : '/login'} replace />;
}

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route element={<AppShell />}>
            <Route path="/admin/skus" element={<RequireRole role="ADMIN"><SkuMaster /></RequireRole>} />
            <Route path="/admin/skus/new" element={<RequireRole role="ADMIN"><SkuEditor /></RequireRole>} />
            <Route path="/admin/skus/:skuId" element={<RequireRole role="ADMIN"><SkuEditor key="edit" /></RequireRole>} />
            <Route path="/designer/library" element={<RequireRole role="DESIGNER"><DesignLibrary /></RequireRole>} />
            <Route path="/designer/designs/:designId" element={<RequireRole role="DESIGNER"><DesignerCanvas /></RequireRole>} />
            <Route path="/consultant/library" element={<RequireRole role="CONSULTANT"><PublishedLibrary /></RequireRole>} />
            <Route path="/consultant/projects" element={<RequireRole role="CONSULTANT"><ProjectList /></RequireRole>} />
            <Route path="/consultant/projects/:projectId" element={<RequireRole role="CONSULTANT"><ConsultantCanvas /></RequireRole>} />
            <Route path="/consultant/projects/:projectId/pdf" element={<RequireRole role="CONSULTANT"><ProjectPdf /></RequireRole>} />
          </Route>
          <Route path="*" element={<Home />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
