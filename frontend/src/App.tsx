import './app.css';

const highlights = [
  { title: 'Discover', description: 'Find events by interest, date, and location.' },
  { title: 'Book', description: 'Keep registrations and ticket details together.' },
  { title: 'Organize', description: 'Publish events and manage attendee activity.' },
];

function App() {
  return (
    <main className="page-shell">
      <header className="site-header">
        <a className="brand" href="/" aria-label="EventHub home">EventHub</a>
        <span className="status-label">A better way to meet</span>
      </header>

      <section className="hero" aria-labelledby="hero-title">
        <p className="eyebrow">YOUR NEXT EXPERIENCE STARTS HERE</p>
        <h1 id="hero-title">Make room for <span>something memorable.</span></h1>
        <p className="hero-copy">Explore experiences, reserve your place, and bring people together with EventHub.</p>
        <a className="primary-link" href="#how-it-works">Explore the platform</a>
      </section>

      <section className="highlights" id="how-it-works" aria-label="Platform features">
        {highlights.map((item) => (
          <article className="highlight-card" key={item.title}>
            <h2>{item.title}</h2>
            <p>{item.description}</p>
          </article>
        ))}
      </section>
      <footer className="site-footer">EventHub · Discover. Connect. Experience.</footer>
    </main>
  );
}

export default App;
