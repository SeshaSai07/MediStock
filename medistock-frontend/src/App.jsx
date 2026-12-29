import { BrowserRouter, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout.jsx';
import HomePage from './pages/HomePage.jsx';
import PlaceholderPage from './pages/PlaceholderPage.jsx';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route path="/" element={<HomePage />} />
          <Route
            path="/categories"
            element={
              <PlaceholderPage
                title="Categories"
                endpoint="/api/categories"
                note="Full Category management UI screens begin on Day 4 of the MediStock sprint. On Day 1, verify CRUD endpoints directly against the backend API."
              />
            }
          />
          <Route
            path="/suppliers"
            element={
              <PlaceholderPage
                title="Suppliers"
                endpoint="/api/suppliers"
                note="Full Supplier management UI screens begin on Day 4 of the MediStock sprint. On Day 1, verify CRUD endpoints directly against the backend API."
              />
            }
          />
          <Route
            path="*"
            element={
              <PlaceholderPage
                title="Page Not Found"
                note="This route is not part of the Day 1 scaffold."
              />
            }
          />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
