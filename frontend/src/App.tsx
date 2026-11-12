import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthProvider'
import RequireAuth from './components/RequireAuth'
import LoginPage from './pages/LoginPage'
import SubjectPage from './pages/SubjectPage'
import SubjectsPage from './pages/SubjectsPage'

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/entrar" element={<LoginPage />} />
          <Route element={<RequireAuth />}>
            <Route index element={<SubjectsPage />} />
            <Route path="disciplinas/:subjectId" element={<SubjectPage />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}