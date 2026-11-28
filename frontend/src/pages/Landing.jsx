import { Link } from 'react-router-dom'

const FEATURES = [
  ['DSA practice', 'Solve problems in JavaScript or Python with instant test results and hints.'],
  ['Voice and video interviews', 'Speak your answers, get follow-up questions and feedback on fillers, pace and clarity.'],
  ['Resume ATS score', 'See how your resume matches a job description and what to fix.'],
  ['Collaborative coding', 'Share a link and code together live, with cursors and chat.'],
  ['Learning roadmap', 'A weekly plan built from your weak topics and interview scores.'],
]

export default function Landing() {
  return (
    <>
      <section className="hero">
        <h1>Practise the whole interview, <em>then fix what is weak.</em></h1>
        <p>Coding, speaking and your resume in one place, with a weekly plan that follows your results.</p>
        <Link className="btn large" to="/login?mode=register">Create a free account</Link>
      </section>
      <section className="grid features">
        {FEATURES.map(([title, text]) => (
          <article className="card" key={title}><h3>{title}</h3><p className="muted">{text}</p></article>
        ))}
      </section>
    </>
  )
}
