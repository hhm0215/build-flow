import { useNavigate } from 'react-router-dom'
import { motion } from 'motion/react'
import {
  ArrowRight, Bell, Building2, Camera, FileSpreadsheet, FileText, HardHat, LayoutDashboard,
  LogIn, MessageSquare, Receipt, ShieldCheck, ShoppingBag, Zap,
} from 'lucide-react'
import { useAuthStore } from '../../stores/authStore'
import './onboarding.css'

/**
 * 로그인 전 공개 소개 페이지. 실제 업무 데이터는 쓰지 않고 정적 안내만 담는다(공개 화면).
 * 가족 사용자에게는 사용 순서를, 포트폴리오로 보는 사람에게는 기술 구성을 보여 준다.
 */

const LIFECYCLE = [
  { step: '수주', title: '견적을 낸다', body: '공내역서 엑셀·사진을 올리면 품목이 채워진 견적 초안이 만들어집니다. 현장 칸에 이름만 쓰면 수주 전 현장이 함께 생깁니다.' },
  { step: '시공', title: '돈 나간 것을 붙인다', body: '자재 매입과 세금계산서를 현장에 연결합니다. 현장을 모르는 매입은 미배정으로 올려 두고 나중에 고릅니다.' },
  { step: '정산', title: '받을 돈을 확인한다', body: '매출 세금계산서와 입금을 맞춰 미수금을 봅니다. 현장별 마진·마진율이 자동으로 계산됩니다.' },
  { step: '완료', title: '보증까지 마무리한다', body: '하자보증보험 PDF를 올리면 보증 기간을 읽어 두고, 만료가 다가오면 알림으로 알려 줍니다.' },
]

const FEATURES = [
  { icon: LayoutDashboard, title: '대시보드', body: '전체 현장 손익과 미수금을 한 화면에. AI가 숫자를 근거로 요약을 써 줍니다.' },
  { icon: HardHat, title: '현장 관리', body: '현장마다 견적·매입·세금계산서·보증을 한 묶음으로 모아 봅니다.' },
  { icon: Camera, title: '사진으로 견적', body: '손으로 쓴 견적이나 화면 사진을 올리면 품목을 읽고, 과거 견적 단가로 빈칸을 채웁니다.' },
  { icon: FileSpreadsheet, title: '엑셀 왕복', body: '회사 견적서 양식 그대로 내려받고, 엑셀에서 고친 뒤 다시 올리면 바뀐 부분만 보여 주고 반영합니다.' },
  { icon: ShoppingBag, title: '매입 내역', body: '세금계산서의 매입 탭에서 매입과 지출을 함께 확인합니다.' },
  { icon: Receipt, title: '세금계산서', body: '매출·매입 계산서와 입금 확인으로 미수금을 추적합니다.' },
  { icon: ShieldCheck, title: '보증보험', body: '하자보증보험 PDF에서 보증 기간·금액을 읽고, 틀린 값은 손으로 고칠 수 있습니다.' },
  { icon: MessageSquare, title: 'AI 채팅', body: '"이번 달 마진 제일 낮은 현장은?"처럼 물으면 실제 데이터를 조회해 답합니다.' },
]

const QUICK_START = [
  { icon: FileText, text: '견적서 → "견적서 작성"(또는 "사진으로 견적")을 누릅니다.' },
  { icon: HardHat, text: '현장 칸에 현장 이름을 씁니다. 없는 현장이면 "새 현장 만들기"가 나옵니다.' },
  { icon: Building2, text: '품목을 확인하고 저장합니다. 거래처는 나중에 현장 화면에서 붙여도 됩니다.' },
  { icon: ShieldCheck, text: '수주가 되면 "확정"을 누릅니다. 현장 매출은 매출 세금계산서를 기준으로 계산합니다.' },
  { icon: Bell, text: '이후 매입·세금계산서를 올리면 대시보드와 알림이 알아서 따라옵니다.' },
]

const STACK = [
  { group: '백엔드', items: ['Java 17', 'Spring Boot 3.3', 'Spring Cloud (Gateway·Eureka·Config·OpenFeign)', 'JPA', 'Flyway'] },
  { group: '데이터·메시징', items: ['MySQL (서비스별 스키마)', 'Kafka (KRaft)', 'Transactional Outbox', 'Redis (토큰 상태)'] },
  { group: '프론트엔드', items: ['React 18', 'TypeScript', 'Vite', 'Ant Design', 'TanStack Query', 'Zustand', 'MSW'] },
  { group: 'AI', items: ['Claude API (사진 판독)', 'Ollama 로컬 모델 (요약·채팅·공내역서 파싱)', 'PDFBox (보증서 추출)'] },
  { group: '운영', items: ['Docker Compose', 'Caddy (TLS)', 'GitHub Actions CI', 'VPS 배포 전 백업·격리 복원 검증'] },
]

const SERVICES = ['gateway', 'auth', 'site', 'estimate', 'purchase', 'tax', 'notification', 'chat', 'eureka', 'config']

const HIGHLIGHTS = [
  '서비스마다 DB 스키마를 나누고, 서비스 간 조회는 OpenFeign·변경 전파는 Kafka 이벤트로만 합니다.',
  '손익 이벤트는 Transactional Outbox로 발행해 DB 롤백과 메시지가 어긋나지 않게 하고, eventId로 중복 소비를 막습니다.',
  '금액은 DECIMAL 범위와 반올림 없는 저장을 서버에서 검증합니다. 화면 검증만 믿지 않습니다.',
  '원본 파일(사진·엑셀·PDF)은 SHA-256과 함께 보관하고 AI 해석 결과와 분리해 사용자가 확정합니다.',
  '배포 때마다 백업을 별도 DB에 복원해 행 수를 대조한 뒤에만 새 버전을 띄웁니다.',
]

export default function OnboardingPage() {
  const navigate = useNavigate()
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated)
  const enter = () => navigate(isAuthenticated ? '/dashboard' : '/login')
  const enterLabel = isAuthenticated ? '대시보드로 들어가기' : '관리자 로그인'

  return (
    <div className="ob-page">
      <header className="ob-topbar">
        <div className="ob-brand">
          <span className="ob-logo"><Zap size={16} /></span>
          BuildFlow
        </div>
        <nav className="ob-topnav" aria-label="소개 목차">
          <a href="#flow">업무 흐름</a>
          <a href="#features">기능</a>
          <a href="#start">처음 쓰는 법</a>
          <a href="#tech">기술 구성</a>
        </nav>
        <button type="button" className="ob-btn ob-btn-primary ob-btn-sm" onClick={enter}>
          <LogIn size={14} /> {enterLabel}
        </button>
      </header>

      <main>
        <section className="ob-hero">
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.5 }}>
            <p className="ob-eyebrow">소규모 시공업체를 위한 현장 업무 관리</p>
            <h1>현장 하나에,<br />견적부터 보증까지 모입니다.</h1>
            <p className="ob-lead">
              견적서·매입·세금계산서·하자보증보험을 현장별로 묶고, 마진과 미수금을 자동으로 계산합니다.
              실제 가족 시공업체가 매일 쓰는 운영 서비스이자, 1인 개발 MSA 포트폴리오입니다.
            </p>
            <div className="ob-cta">
              <button type="button" className="ob-btn ob-btn-primary" onClick={enter}>
                {enterLabel} <ArrowRight size={16} />
              </button>
              <a className="ob-btn ob-btn-ghost" href="#start">처음 쓰는 법 보기</a>
            </div>
          </motion.div>
          <motion.div
            className="ob-hero-card"
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.1 }}
            aria-hidden="true"
          >
            <div className="ob-formula"><span>마진</span> = 매출 계산서(공급가액) − 매입 합계</div>
            <div className="ob-formula"><span>마진율</span> = 마진 ÷ 매출 계산서(공급가액) × 100</div>
            <div className="ob-formula"><span>미수금</span> = 매출 계산서 − 입금 확인</div>
            <p className="ob-hero-note">숫자는 모두 현장 단위로 자동 집계됩니다.</p>
          </motion.div>
        </section>

        <section id="flow" className="ob-section">
          <h2>업무 흐름</h2>
          <p className="ob-section-lead">현장 하나가 거치는 네 단계를 그대로 화면에 옮겼습니다.</p>
          <ol className="ob-flow">
            {LIFECYCLE.map((s, i) => (
              <li key={s.step} className="ob-card">
                <span className="ob-step">{i + 1}. {s.step}</span>
                <h3>{s.title}</h3>
                <p>{s.body}</p>
              </li>
            ))}
          </ol>
        </section>

        <section id="features" className="ob-section">
          <h2>기능</h2>
          <div className="ob-grid">
            {FEATURES.map(({ icon: Icon, title, body }) => (
              <article key={title} className="ob-card">
                <span className="ob-icon"><Icon size={18} /></span>
                <h3>{title}</h3>
                <p>{body}</p>
              </article>
            ))}
          </div>
        </section>

        <section id="start" className="ob-section">
          <h2>처음 쓰는 법</h2>
          <p className="ob-section-lead">현장을 따로 먼저 만들 필요 없습니다. 견적서에서 시작하세요.</p>
          <ol className="ob-steps">
            {QUICK_START.map(({ icon: Icon, text }, i) => (
              <li key={text}>
                <span className="ob-step-num">{i + 1}</span>
                <Icon size={16} className="ob-step-icon" />
                <span>{text}</span>
              </li>
            ))}
          </ol>
        </section>

        <section id="tech" className="ob-section">
          <h2>기술 구성</h2>
          <p className="ob-section-lead">
            Spring Cloud 기반 마이크로서비스 {SERVICES.length}개와 React 프론트엔드. 서비스 경계를 지키면서 실제 운영에서 버티도록 만들었습니다.
          </p>
          <div className="ob-services" aria-label="서비스 구성">
            {SERVICES.map((s) => <span key={s} className="ob-chip">{s}</span>)}
          </div>
          <div className="ob-tech">
            <div className="ob-stack">
              {STACK.map((g) => (
                <div key={g.group} className="ob-stack-row">
                  <h3>{g.group}</h3>
                  <div className="ob-stack-items">
                    {g.items.map((item) => <span key={item} className="ob-chip ob-chip-soft">{item}</span>)}
                  </div>
                </div>
              ))}
            </div>
            <ul className="ob-highlights">
              {HIGHLIGHTS.map((h) => <li key={h}>{h}</li>)}
            </ul>
          </div>
        </section>

        <section className="ob-final">
          <h2>업무를 시작할까요?</h2>
          <button type="button" className="ob-btn ob-btn-primary" onClick={enter}>
            {enterLabel} <ArrowRight size={16} />
          </button>
        </section>
      </main>

      <footer className="ob-footer">
        BuildFlow · 1인 개발 · 가족 시공업체 실사용 운영 중
      </footer>
    </div>
  )
}
