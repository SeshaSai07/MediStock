import { Link, NavLink, Outlet } from 'react-router-dom';

const activeClass = ({ isActive }) => (isActive ? 'nav-link active' : 'nav-link');

export default function Layout() {
  return (
    <div className="app-shell">
      <header className="navbar">
        <div className="navbar-inner">
          <Link to="/" className="brand">
            <span className="brand-mark">+</span>
            <span>MediStock</span>
            <span className="badge-day">Day 1</span>
          </Link>

          <nav className="nav-links" aria-label="Main navigation">
            <NavLink to="/" end className={activeClass}>
              Status
            </NavLink>
            <NavLink to="/categories" className={activeClass}>
              Categories
            </NavLink>
            <NavLink to="/suppliers" className={activeClass}>
              Suppliers
            </NavLink>
            <span className="nav-link-muted" title="Scheduled for upcoming sprint days">
              Medicines (Day 2+)
            </span>
            <span className="nav-link-muted" title="Scheduled for upcoming sprint days">
              Purchases (Day 3+)
            </span>
            <span className="nav-link-muted" title="Scheduled for upcoming sprint days">
              Sales (Day 3+)
            </span>
          </nav>
        </div>
      </header>

      <main className="main-content">
        <Outlet />
      </main>

      <footer className="footer">
        MediStock Smart Pharmacy Inventory &bull; Day 1 Foundations &amp; Master Data Setup
      </footer>
    </div>
  );
}
