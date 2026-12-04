import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, useLocation } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import { useAuthStore } from './stores/authStore'

vi.mock('./api/sites.api', () => ({
  useSite: () => ({ data: undefined }),
}))
vi.mock('./pages/auth/LoginPage', () => ({ default: () => <p>로그인 화면</p> }))
vi.mock('./pages/dashboard/DashboardPage', () => ({ default: () => <p>대시보드 본문</p> }))
vi.mock('./components/NotificationBell', () => ({ default: () => <span>알림 벨</span> }))
vi.mock('./components/chat/ChatPanel', () => ({ default: () => null }))
vi.mock('./components/LogoutButton', () => ({ default: () => <button type="button">로그아웃</button> }))

function LocationProbe() {
  const location = useLocation()
  return <output data-testid="location">{location.pathname}</output>
}

function renderApp(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App />
      <LocationProbe />
    </MemoryRouter>,
  )
}

afterEach(() => {
  useAuthStore.setState({ accessToken: null, refreshToken: null, sessionId: null, isAuthenticated: false })
})

describe('App 라우트 — 없는 주소', () => {
  it('로그인 상태면 레이아웃 안에서 404 안내와 대시보드 버튼을 보여 준다', async () => {
    useAuthStore.setState({ accessToken: 'a', refreshToken: 'r', sessionId: 's', isAuthenticated: true })
    renderApp('/no-such-page')

    expect(screen.getByText('페이지를 찾을 수 없습니다')).toBeInTheDocument()
    // 레이아웃(주 메뉴)이 함께 렌더돼 메뉴로 바로 이동할 수 있다
    expect(screen.getByRole('navigation', { name: '주 메뉴' })).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: '대시보드로' }))
    expect(screen.getByTestId('location')).toHaveTextContent('/dashboard')
    expect(await screen.findByText('대시보드 본문')).toBeInTheDocument()
  })

  it('로그인 안 된 상태면 없는 주소도 로그인 화면으로 보낸다', () => {
    renderApp('/no-such-page')

    expect(screen.getByTestId('location')).toHaveTextContent('/login')
    expect(screen.getByText('로그인 화면')).toBeInTheDocument()
    expect(screen.queryByText('페이지를 찾을 수 없습니다')).not.toBeInTheDocument()
  })
})

describe('App 라우트 — 공개 소개 페이지', () => {
  it('로그인 전 첫 주소는 소개 페이지이고 관리자 로그인 버튼으로 로그인 화면에 간다', () => {
    renderApp('/')

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('견적부터 보증까지')
    fireEvent.click(screen.getAllByRole('button', { name: /관리자 로그인/ })[0])

    expect(screen.getByTestId('location')).toHaveTextContent('/login')
    expect(screen.getByText('로그인 화면')).toBeInTheDocument()
  })

  it('로그인 상태면 첫 주소는 지금처럼 대시보드로 간다', async () => {
    useAuthStore.setState({ accessToken: 'a', refreshToken: 'r', sessionId: 's', isAuthenticated: true })
    renderApp('/')

    expect(screen.getByTestId('location')).toHaveTextContent('/dashboard')
    expect(await screen.findByText('대시보드 본문')).toBeInTheDocument()
  })

  it('로그인 상태에서 사용 안내를 열면 대시보드로 들어가는 버튼을 보인다', () => {
    useAuthStore.setState({ accessToken: 'a', refreshToken: 'r', sessionId: 's', isAuthenticated: true })
    renderApp('/guide')

    fireEvent.click(screen.getAllByRole('button', { name: /대시보드로 들어가기/ })[0])
    expect(screen.getByTestId('location')).toHaveTextContent('/dashboard')
  })

  it('업무 화면은 여전히 로그인이 필요하다', () => {
    renderApp('/estimates')

    expect(screen.getByTestId('location')).toHaveTextContent('/login')
  })
})

