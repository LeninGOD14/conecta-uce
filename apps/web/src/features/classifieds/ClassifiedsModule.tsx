import { useCallback, useEffect, useState } from 'react';
import type { ClassifiedListing } from '@conectauce/contracts';
import { deleteClassified, fetchMyClassifieds } from '../../api/classifieds';
import { ClassifiedDetailView } from './ClassifiedDetailView';
import { ClassifiedFormView } from './ClassifiedFormView';
import { MyClassifiedsView } from './MyClassifiedsView';

type ClassifiedsRoute =
  | { mode: 'list' }
  | { mode: 'create' }
  | { mode: 'edit'; listing: ClassifiedListing }
  | { mode: 'detail'; listing: ClassifiedListing };

export function ClassifiedsModule() {
  const [route, setRoute] = useState<ClassifiedsRoute>({ mode: 'list' });
  const [listings, setListings] = useState<ClassifiedListing[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadListings = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchMyClassifieds();
      setListings(data);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'No se pudieron cargar tus publicaciones.',
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadListings();
  }, [loadListings]);

  async function handleDelete(listing: ClassifiedListing) {
    const confirmed = window.confirm(
      `¿Seguro que deseas eliminar "${listing.title}"? Esta acción no se puede deshacer.`,
    );
    if (!confirmed) return;

    setError(null);
    try {
      await deleteClassified(listing.id);
      setListings((prev) => prev.filter((item) => item.id !== listing.id));
      setRoute({ mode: 'list' });
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'No se pudo eliminar la publicación.',
      );
    }
  }

  function handleSaved(saved: ClassifiedListing) {
    setListings((prev) => {
      const exists = prev.some((item) => item.id === saved.id);
      return exists
        ? prev.map((item) => (item.id === saved.id ? saved : item))
        : [saved, ...prev];
    });
    setRoute({ mode: 'detail', listing: saved });
  }

  if (route.mode === 'create') {
    return (
      <ClassifiedFormView
        onCancel={() => setRoute({ mode: 'list' })}
        onSaved={handleSaved}
      />
    );
  }

  if (route.mode === 'edit') {
    return (
      <ClassifiedFormView
        initialListing={route.listing}
        onCancel={() => setRoute({ mode: 'detail', listing: route.listing })}
        onSaved={handleSaved}
      />
    );
  }

  if (route.mode === 'detail') {
    return (
      <ClassifiedDetailView
        listing={route.listing}
        onBack={() => setRoute({ mode: 'list' })}
        onEdit={(listing) => setRoute({ mode: 'edit', listing })}
        onDelete={handleDelete}
      />
    );
  }

  return (
    <MyClassifiedsView
      listings={listings}
      loading={loading}
      error={error}
      onCreateNew={() => setRoute({ mode: 'create' })}
      onViewDetail={(listing) => setRoute({ mode: 'detail', listing })}
      onEdit={(listing) => setRoute({ mode: 'edit', listing })}
      onDelete={handleDelete}
      onReload={() => void loadListings()}
    />
  );
}
