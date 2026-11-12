export type Letter = 'A' | 'B' | 'C' | 'D'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'

export interface User {
  id: number
  name: string
  email: string
  active: boolean
}
export interface NewUser {
  name: string
  email: string
  password: string
}
export interface Subject {
  id: number
  title: string
  userId: number
}
export interface Material {
  id: number
  subjectId: number
  fileName: string
  contentType: string
  uploadDate: string
}
export interface Summary {
  id: number
  materialId: number
  content: string
  createdAt: string
}
export interface ChatMessage {
  id: number
  role: string
  content: string
}
export interface QuizQuestion {
  id: number
  question: string
  optionA: string
  optionB: string
  optionC: string
  optionD: string
}
export interface QuizSession {
  sessionId: number
  totalQuestions: number
  difficulty: string
  questions: QuizQuestion[]
}
export interface QuizAnswer {
  correct: boolean
  correctAnswer: Letter
  explanation: string | null
}
export interface QuizResult {
  total: number
  correct: number
  percentage: number
}
export interface FollowUp {
  topic: string | null
  question: string
  optionA: string
  optionB: string
  optionC: string
  optionD: string
  correctAnswer: Letter
}
export interface Flashcard {
  id: number
  question: string
  answer: string
}
export interface TopicPerformance {
  topic: string
  totalQuestions: number
  correctAnswers: number
  accuracy: number
}
export interface StudyProfile {
  userId: number
  totalQuestions: number
  totalCorrectAnswers: number
  overallAccuracy: number
  strongestTopic: string | null
  weakestTopic: string | null
}