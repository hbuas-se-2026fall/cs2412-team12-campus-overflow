import type { ReactElement } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';

import { AppShell } from '@/shared/layout/AppShell';
import { useSessionStore } from '@/shared/store/sessionStore';
import { NotFoundPage } from '@/pages/NotFoundPage';
import { LoginPage } from '@/pages/auth/LoginPage';
import { RegisterPage } from '@/pages/auth/RegisterPage';
import { NewQuestionPage } from '@/pages/questions/NewQuestionPage';
import { QuestionDetailPage } from '@/pages/questions/QuestionDetailPage';
import { QuestionListPage } from '@/pages/questions/QuestionListPage';

/** 未登录一律去登录页，并记住原本要去的地址。 */
function RequireAuth({ children }: { children: ReactElement }): ReactElement {
  const user = useSessionStore((state) => state.user);
  const location = useLocation();
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  return children;
}

/**
 * 路由表：
 *  - /login           登录（公开）
 *  - /register        注册（公开）
 *  - /questions       问题列表（需登录）
 *  - /questions/new   发布问题（需登录）
 *  - /questions/:id   问题详情（需登录）
 */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route
        element={
          <RequireAuth>
            <AppShell />
          </RequireAuth>
        }
      >
        <Route index element={<Navigate to="/questions" replace />} />
        <Route path="/questions" element={<QuestionListPage />} />
        <Route path="/questions/new" element={<NewQuestionPage />} />
        <Route path="/questions/:id" element={<QuestionDetailPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
