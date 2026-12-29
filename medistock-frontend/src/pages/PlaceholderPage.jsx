import { Link } from 'react-router-dom';

export default function PlaceholderPage({ title, endpoint, note }) {
  return (
    <section className="card">
      <h1 className="page-title">{title}</h1>
      <p className="page-subtitle" style={{ marginBottom: '1rem' }}>
        {note}
      </p>
      {endpoint && (
        <p style={{ margin: '0 0 1.25rem', fontSize: '0.92rem' }}>
          Backend REST API ready on Day 1: <code>{endpoint}</code>
        </p>
      )}
      <Link to="/" className="nav-link active" style={{ display: 'inline-block' }}>
        &larr; Back to Connectivity Check
      </Link>
    </section>
  );
}
