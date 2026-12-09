import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { Button, Layout, Menu, Space, Spin, Tag, Typography } from 'antd';

import { useSessionStore } from '@/shared/store/sessionStore';
import { useUiStore } from '@/shared/store/uiStore';
import { ReputationBadge } from '@/features/questions/components/ReputationBadge';

const { Header, Sider, Content } = Layout;

/**
 * 应用外壳：Header + Sidebar + Outlet。
 *
 * <p>全局只负责两件事：展示当前登录用户与全局 Loading；未登录由路由守卫拦到 /login。</p>
 */
export function AppShell() {
  const location = useLocation();
  const navigate = useNavigate();
  const user = useSessionStore((state) => state.user);
  const logout = useSessionStore((state) => state.logout);
  const pendingRequests = useUiStore((state) => state.pendingRequests);

  const selectedKey = location.pathname === '/questions/new' ? '/questions/new' : '/questions';

  const handleLogout = (): void => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          background: '#fff',
          paddingInline: 24,
          borderBottom: '1px solid #f0f0f0',
        }}
      >
        <Space size="middle">
          <Typography.Title level={4} style={{ margin: 0 }}>
            CampusOverflow
          </Typography.Title>
          <Tag color="blue">Sprint 4 · v1.0-final</Tag>
        </Space>

        <Space size="middle">
          {pendingRequests > 0 ? <Spin size="small" /> : null}
          {user ? (
            <>
              <Typography.Text type="secondary">当前用户：{user.nickname}</Typography.Text>
              <ReputationBadge userId={user.id} />
              <Button size="small" onClick={handleLogout}>
                退出登录
              </Button>
            </>
          ) : null}
          <Link to="/questions/new">
            <Button type="primary">我要提问</Button>
          </Link>
        </Space>
      </Header>

      <Layout>
        <Sider width={200} theme="light">
          <Menu
            mode="inline"
            selectedKeys={[selectedKey]}
            style={{ height: '100%', borderInlineEnd: 0 }}
            items={[
              { key: '/questions', label: <Link to="/questions">全部问题</Link> },
              { key: '/questions/new', label: <Link to="/questions/new">我要提问</Link> },
            ]}
          />
        </Sider>

        <Content style={{ padding: 24 }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
